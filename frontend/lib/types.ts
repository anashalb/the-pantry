export interface RecipeIngredientRequest {
  ingredient_id: string;
  quantity: number;
  measurement_unit: string;
  preparation_method: string;
}

export interface RecipeStepRequest {
  instructions: string;
}

export interface RecipeRequest {
  name: string;
  description: string;
  ready_in_time_minutes: number;
  cooking_time_minutes: number;
  preparation_time_minutes: number;
  servings: number;
  ingredients: RecipeIngredientRequest[];
  steps: RecipeStepRequest[];
}

export interface RecipeIngredientDto {
  ingredient_id: string;
  ingredient_name: string;
  preparation_method: string;
  quantity: number;
  measurement_unit: string;
}

export interface RecipeStepDto {
  step_number: number;
  instructions: string;
}

export interface RecipeDetailsDto {
  recipe_id: string;
  name: string;
  description: string;
  cooking_time_minutes: number;
  preparation_time_minutes: number;
  ready_in_time_minutes: number;
  servings: number;
  ingredients: RecipeIngredientDto[];
  steps: RecipeStepDto[];
  /** Id of the user who created the recipe; only they can change it. */
  created_by: string | null;
}

export interface UserRecipeDto {
  recipe_id: string;
  name: string;
  description: string;
  cooking_time_minutes: number;
  preparation_time_minutes: number;
  ready_in_time_minutes: number;
  servings: number;
}

export interface PaginatedResult<T> {
  total: number;
  count: number;
  items: T[];
}

export interface UpsertRecipeDto {
  recipe_id: string;
}

export interface CreateIngredientDto {
  ingredient_id: string;
}

export interface IngredientRequest {
  name: string;
  measurement_unit: string;
}

export interface UnitDto {
  short_name: string;
  long_name: string;
  type: "VOLUME" | "WEIGHT" | "COUNT";
  system: "METRIC" | "IMPERIAL" | "UNIVERSAL";
  /** Unit that to_base_factor is expressed in; null when the unit cannot be converted. */
  base_unit: string | null;
  to_base_factor: number | null;
}

export type UnitSystem = "METRIC" | "IMPERIAL";

export interface Credentials {
  email: string;
  password: string;
}

export interface AuthDto {
  user_id: string;
  access_token: string;
  token_type: string;
  /** Seconds until the access token expires. */
  expires_in: number;
}

export interface ImportRecipeRequest {
  url: string;
}

export interface ApiError {
  error_code: string;
  message: string;
  timestamp: string;
}
