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
  Credentials,
  AuthDto,
  ApiError,
} from "./types";
import { clearSession, readSession } from "./session";

const BASE_URL = process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:8080";

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const session = readSession();
  const headers: Record<string, string> = { "Content-Type": "application/json" };
  if (session) headers.Authorization = `Bearer ${session.token}`;

  const res = await fetch(`${BASE_URL}${path}`, { headers, ...init });

  if (res.status === 204) return undefined as T;

  const json = await res.json();

  if (!res.ok) {
    const err = json as ApiError;
    // The token was rejected (expired, or the server restarted): go back to the sign-in form
    if (res.status === 401 && err.error_code === "UNAUTHENTICATED" && session) {
      clearSession();
    }
    throw new Error(err.message ?? "An unexpected error occurred");
  }

  return json.data as T;
}

export const api = {
  auth: {
    register: (body: Credentials): Promise<AuthDto> =>
      request("/auth/register", { method: "POST", body: JSON.stringify(body) }),

    login: (body: Credentials): Promise<AuthDto> =>
      request("/auth/login", { method: "POST", body: JSON.stringify(body) }),
  },

  recipes: {
    list: (
      userId: string,
      page = 0,
      size = 20,
      sort = "createdAt"
    ): Promise<PaginatedResult<UserRecipeDto>> =>
      request(`/users/${userId}/recipes?page=${page}&size=${size}&sort=${sort}`),

    // Options convert or scale ingredient quantities for display only.
    // Omit them when loading a recipe for editing, so the original values are kept.
    get: (
      recipeId: string,
      options: { unitSystem?: UnitSystem; servings?: number } = {}
    ): Promise<RecipeDetailsDto> => {
      const params = new URLSearchParams();
      if (options.unitSystem) params.set("unit_system", options.unitSystem);
      if (options.servings) params.set("servings", String(options.servings));
      const query = params.toString();
      return request(`/recipes/${recipeId}${query ? `?${query}` : ""}`);
    },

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
