"use client";

import { useEffect, useState } from "react";
import { useParams } from "next/navigation";
import { toast } from "sonner";
import { api } from "@/lib/api";
import type { RecipeDetailsDto } from "@/lib/types";
import { RecipeForm } from "@/components/recipe-form";
import { RequireSession } from "@/components/require-session";
import { Skeleton } from "@/components/ui/skeleton";

export default function EditRecipePage() {
  const { id } = useParams<{ id: string }>();
  const [recipe, setRecipe] = useState<RecipeDetailsDto | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    api.recipes
      .get(id)
      .then(setRecipe)
      .catch((err) => toast.error(err instanceof Error ? err.message : "Failed to load recipe"))
      .finally(() => setLoading(false));
  }, [id]);

  if (loading) {
    return (
      <div className="max-w-2xl space-y-4">
        <Skeleton className="h-8 w-40" />
        <Skeleton className="h-10 w-full" />
        <Skeleton className="h-20 w-full" />
      </div>
    );
  }

  if (!recipe) return <p className="text-muted-foreground">Recipe not found.</p>;

  return (
    <RequireSession>
      <div className="max-w-2xl space-y-6">
        <h1 className="text-2xl font-bold">Edit Recipe</h1>
        <RecipeForm initial={recipe} recipeId={id} />
      </div>
    </RequireSession>
  );
}
