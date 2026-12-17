import type {
  RecipeRequest,
  RecipeDetailsDto,
  UserRecipeDto,
  PaginatedResult,
  UpsertRecipeDto,
  CreateIngredientDto,
  IngredientRequest,
  ImportRecipeRequest,
  UnitDto,
  UnitSystem,
  ApiError,
} from "./types";

const BASE_URL = process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:8080";

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const res = await fetch(`${BASE_URL}${path}`, {
    headers: { "Content-Type": "application/json" },
    ...init,
  });

  if (res.status === 204) return undefined as T;

  const json = await res.json();

  if (!res.ok) {
    const err = json as ApiError;
    throw new Error(err.message ?? "An unexpected error occurred");
  }

  return json.data as T;
}

// Recipes
export const api = {
  recipes: {
    list: (
      userId: string,
      page = 0,
      size = 20,
      sort = "createdAt"
    ): Promise<PaginatedResult<UserRecipeDto>> =>
      request(`/users/${userId}/recipes?page=${page}&size=${size}&sort=${sort}`),

    // Pass unitSystem to have ingredient quantities converted for display.
    // Omit it when loading a recipe for editing, so the original values are kept.
    get: (recipeId: string, unitSystem?: UnitSystem): Promise<RecipeDetailsDto> =>
      request(`/recipes/${recipeId}${unitSystem ? `?unit_system=${unitSystem}` : ""}`),

    create: (body: RecipeRequest): Promise<UpsertRecipeDto> =>
      request("/recipes", { method: "POST", body: JSON.stringify(body) }),

    update: (recipeId: string, body: RecipeRequest): Promise<UpsertRecipeDto> =>
      request(`/recipes/${recipeId}`, {
        method: "PUT",
        body: JSON.stringify(body),
      }),

    delete: (recipeId: string): Promise<void> =>
      request(`/recipes/${recipeId}`, { method: "DELETE" }),

    importFromUrl: (body: ImportRecipeRequest): Promise<UpsertRecipeDto> =>
      request("/recipes/import", { method: "POST", body: JSON.stringify(body) }),
  },

  ingredients: {
    create: (body: IngredientRequest): Promise<CreateIngredientDto> =>
      request("/ingredients", { method: "POST", body: JSON.stringify(body) }),
  },

  units: {
    list: (): Promise<UnitDto[]> => request("/units"),
  },
};
