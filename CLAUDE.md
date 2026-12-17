# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

**The Pantry** is a recipe manager: `recipeService/` is a Spring Boot 3.4.3 REST API (Java 23, PostgreSQL, Gradle) and `frontend/` is a Next.js app that talks to it.

## Commands

All commands run from the `recipeService/` directory.

```bash
# Build
./gradlew build

# Run (requires PostgreSQL on localhost:5432)
./gradlew bootRun

# Run all tests
./gradlew test

# Run a single test class
./gradlew test --tests "com.thepantry.recipeservice.domains.businessRules.RecipeNameLengthShouldBeAtLeastThreeCharsTests"
```

Tests run against a real PostgreSQL 17 started by Testcontainers (profile: `test`), so **Docker must be running**. Dev profile connects to PostgreSQL at `localhost:5432/recipes_service` (username: `anas`, password: `root`).

The schema is owned by **Flyway**: migrations live in `src/main/resources/db/migration` and Hibernate only validates (`ddl-auto: validate`). Change the schema by adding a new `V<n>__*.sql` file, never by editing an applied one. `db/seed` holds sample data applied only in the `dev` and `docker` profiles.

`docker compose up -d --build` (repo root) runs Postgres, the service (:8080), the frontend (:3000) and Adminer (:8081). Set `POSTGRES_HOST_PORT` if 5432 is taken, and `JWT_SECRET` (32+ chars) to keep sign-ins across restarts.

Frontend checks, from `frontend/`: `npx tsc --noEmit`, `npx eslint app components hooks lib`, `npm run build`.

Swagger UI is available at `/swagger-ui` and OpenAPI docs at `/swagger-api`.

## Architecture

The service follows **Domain-Driven Design** with four layers:

### `domains/`
Pure domain model with no framework dependencies. The `Recipe` aggregate root enforces invariants via the **Business Rules pattern**: every setter calls `DomainModel.checkRule(IBusinessRule)`, which throws `BusinessRuleException` if the rule is broken. Business rules live in `domains/businessRules/` and implement `IBusinessRule` (two methods: `isBroken()` + `getMessage()`).

Domain entities use typed IDs (`RecipeId`, `IngredientId`, `UserId`) that extend `TypedIdValueBase` wrapping a UUID.

`IUnitConfiguration` is a domain interface (implemented in infrastructure) for validating measurement units. `MeasurementUnit.of()` validates against it and throws `BusinessRuleException` if the unit is unknown.

### `application/`
Use-case handlers (`UpsertRecipeHandler`, `GetRecipeHandler`, `DeleteRecipeHandler`, `GetRecipesCreatedByUserHandler`, `RegisterUserHandler`, `LoginHandler`) wired as Spring `@Component`s. Each handler depends on `IRecipeRepository` (defined here as an interface) and operates on domain objects, then maps to/from persistence entities. Request/response DTOs live alongside their handlers.

### `infrastructure/`
Organised by domain slice:
- `recipes/`, `ingredients/` — JPA `@Entity` classes (separate from domain models), Spring Data `CrudRepository` interfaces, and the repository implementations (`RecipeRepositoryImpl` implements `IRecipeRepository`)
- `units/UnitConfiguration` — implements `IUnitConfiguration`; the **single source of truth** for valid units (volume, weight and count). Clients read it from `GET /units`; do not duplicate the list elsewhere
- `extraction/` — fetches a recipe page (public http(s) URLs only, see `PublicUrlValidator`) and extracts it with an LLM
- `transactions/SpringTransactionRunner` — implements the application port `ITransactionRunner`
- `users/` — account persistence; `security/` — `SecurityConfig` (filter chain, public routes, JWT encoder/decoder), `JwtTokenIssuer`, `BCryptPasswordHasher`

### `controllers/`
Spring `@RestController`s delegate to application handlers and contain no error handling. Responses are wrapped in `SuccessResponse<T>` or `ErrorResponse` (code + message). `GlobalExceptionHandler` (`@ControllerAdvice`) maps every exception to a response: domain and application exceptions as well as framework-level ones (bad input, missing params, unknown routes). JSON uses `SNAKE_CASE` property naming.

## Key Patterns

- **Upsert via `recipeId` null-check**: `UpsertRecipeHandler.handle(request, recipeId)` creates when `recipeId == null`, updates otherwise.
- **Domain objects never persisted directly**: handlers map `Recipe` → `RecipeEntity` before calling the repository.
- **Business rule violations** surface as the unchecked `BusinessRuleException` from the domain layer; `GlobalExceptionHandler` returns them as 422 with the rule's own `getCode()` (e.g. `RECIPE_NAME_TOO_SHORT`). Codes are part of the API contract; every new rule needs a unique one, listed in `BusinessRuleCodesTests`.
- **Unit conversion** lives in the domain service `UnitConverter`, driven by the `toBaseFactor` on each unit in `UnitConfiguration`. `GET /recipes/{id}?unit_system=metric|imperial` converts quantities for display only; stored values are never changed. `IMPERIAL` means US customary sizes.
- **Multi-write use cases are atomic**: repository write methods are `@Transactional`; a handler that performs several writes wraps them in `ITransactionRunner.inTransaction`, keeping slow network calls outside it.
- **Recipes are loaded as aggregates**: `IRecipeRepository.getRecipe` returns a domain `Recipe` (built with `reconstitute`, which does not re-check rules). Updates load it, call `recipe.update(...)` and save; a missing recipe is `RecipeNotFoundException` (404). `recipe.scaledTo(servings)` backs `GET /recipes/{id}?servings=`.
- **Authentication**: `POST /auth/register` and `POST /auth/login` return a JWT signed by this service (HS256); clients send it as `Authorization: Bearer`. Public routes are listed in `SecurityConfig` (reading a recipe by id, `GET /units`, auth, Swagger, health); everything else needs a token. Controllers read the caller with `CurrentUser.from(jwt)`.
- **Ownership**: a recipe records `createdBy`; only that user may update or delete it (`RecipeAccessDeniedException` → 403), checked in the handlers via `recipe.isOwnedBy`. Recipes with no creator are read-only.
- **Ingredient identity**: an ingredient's id is derived from its normalised name (`IngredientId.fromName`), and saving is an idempotent insert, so the same name never yields two ingredients.
- **Controller tests** are `@WebMvcTest` + `@Import(SecurityConfig.class)`; sign requests in with `TestUsers.signedInAs(userId)`.
