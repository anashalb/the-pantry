"use client";

import { useEffect, useState } from "react";
import { useParams, useRouter } from "next/navigation";
import { toast } from "sonner";
import { api } from "@/lib/api";
import { useSession } from "@/hooks/use-session";
import type { RecipeDetailsDto, UnitSystem } from "@/lib/types";
import { Button } from "@/components/ui/button";
import { Badge } from "@/components/ui/badge";
import { Separator } from "@/components/ui/separator";
import { Skeleton } from "@/components/ui/skeleton";
import {
  Dialog,
  DialogContent,
  DialogHeader,
  DialogTitle,
  DialogFooter,
} from "@/components/ui/dialog";

function DetailSkeleton() {
  return (
    <div className="max-w-2xl space-y-6">
      <Skeleton className="h-8 w-1/2" />
      <Skeleton className="h-4 w-full" />
      <Skeleton className="h-4 w-3/4" />
      <div className="flex gap-2">
        <Skeleton className="h-6 w-20" />
        <Skeleton className="h-6 w-20" />
        <Skeleton className="h-6 w-20" />
      </div>
    </div>
  );
}

const UNIT_SYSTEM_OPTIONS: { label: string; value: UnitSystem | undefined }[] = [
  { label: "As written", value: undefined },
  { label: "Metric", value: "METRIC" },
  { label: "US", value: "IMPERIAL" },
];

export default function RecipeDetailPage() {
  const { id } = useParams<{ id: string }>();
  const router = useRouter();
  const [recipe, setRecipe] = useState<RecipeDetailsDto | null>(null);
  const [loading, setLoading] = useState(true);
  const [deleteOpen, setDeleteOpen] = useState(false);
  const [deleting, setDeleting] = useState(false);
  const { session } = useSession();
  const [unitSystem, setUnitSystem] = useState<UnitSystem | undefined>(undefined);
  // undefined shows the recipe's own number of servings
  const [servings, setServings] = useState<number | undefined>(undefined);

  useEffect(() => {
    let active = true;
    api.recipes
      .get(id, { unitSystem, servings })
      .then((result) => {
        if (active) setRecipe(result);
      })
      .catch((err) => toast.error(err instanceof Error ? err.message : "Failed to load recipe"))
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [id, unitSystem, servings]);

  async function handleDelete() {
    setDeleting(true);
    try {
      await api.recipes.delete(id);
      toast.success("Recipe deleted");
      router.push("/");
    } catch (err) {
      toast.error(err instanceof Error ? err.message : "Failed to delete recipe");
      setDeleting(false);
      setDeleteOpen(false);
    }
  }

  if (loading) return <DetailSkeleton />;
  if (!recipe) return <p className="text-muted-foreground">Recipe not found.</p>;

  // Only the creator can change a recipe; the server enforces this too
  const isOwner = !!session && recipe.created_by === session.userId;

  return (
    <div className="max-w-2xl space-y-8">
      {/* Header */}
      <div className="flex items-start justify-between gap-4 flex-wrap">
        <div className="space-y-1">
          <button
            onClick={() => router.push("/")}
            className="text-sm text-muted-foreground hover:underline"
          >
            ← Back
          </button>
          <h1 className="text-2xl font-bold">{recipe.name}</h1>
          {recipe.description && (
            <p className="text-muted-foreground">{recipe.description}</p>
          )}
        </div>
        {isOwner && (
          <div className="flex gap-2 shrink-0">
            <Button variant="outline" size="sm" onClick={() => router.push(`/recipes/${id}/edit`)}>
              Edit
            </Button>
            <Button
              variant="destructive"
              size="sm"
              onClick={() => setDeleteOpen(true)}
            >
              Delete
            </Button>
          </div>
        )}
      </div>

      {/* Stats */}
      <div className="flex flex-wrap gap-2">
        {recipe.preparation_time_minutes > 0 && (
          <Badge variant="outline">Prep {recipe.preparation_time_minutes} min</Badge>
        )}
        {recipe.cooking_time_minutes > 0 && (
          <Badge variant="outline">Cook {recipe.cooking_time_minutes} min</Badge>
        )}
        {recipe.ready_in_time_minutes > 0 && (
          <Badge variant="outline">Ready in {recipe.ready_in_time_minutes} min</Badge>
        )}
      </div>

      {recipe.servings > 0 && (
        <div className="flex items-center gap-2 text-sm">
          <span className="text-muted-foreground">Servings</span>
          <Button
            type="button"
            size="sm"
            variant="outline"
            aria-label="Fewer servings"
            disabled={recipe.servings <= 1}
            onClick={() => setServings(recipe.servings - 1)}
          >
            −
          </Button>
          <span className="w-6 text-center font-medium">{recipe.servings}</span>
          <Button
            type="button"
            size="sm"
            variant="outline"
            aria-label="More servings"
            onClick={() => setServings(recipe.servings + 1)}
          >
            +
          </Button>
          {servings !== undefined && (
            <Button type="button" size="sm" variant="ghost" onClick={() => setServings(undefined)}>
              Reset
            </Button>
          )}
        </div>
      )}

      <Separator />

      {/* Ingredients */}
      {recipe.ingredients.length > 0 && (
        <section className="space-y-3">
          <div className="flex items-center justify-between gap-2">
            <h2 className="font-semibold text-lg">Ingredients</h2>
            <div className="flex gap-1">
              {UNIT_SYSTEM_OPTIONS.map((option) => (
                <Button
                  key={option.label}
                  type="button"
                  size="sm"
                  variant={unitSystem === option.value ? "default" : "outline"}
                  onClick={() => setUnitSystem(option.value)}
                >
                  {option.label}
                </Button>
              ))}
            </div>
          </div>
          <ul className="space-y-2">
            {recipe.ingredients.map((ing, i) => (
              <li key={i} className="flex items-baseline gap-2 text-sm">
                <span className="font-medium">
                  {ing.quantity} {ing.measurement_unit}
                </span>
                <span>{ing.ingredient_name}</span>
                {ing.preparation_method && (
                  <span className="text-muted-foreground">({ing.preparation_method})</span>
                )}
              </li>
            ))}
          </ul>
        </section>
      )}

      <Separator />

      {/* Steps */}
      {recipe.steps.length > 0 && (
        <section className="space-y-4">
          <h2 className="font-semibold text-lg">Instructions</h2>
          <ol className="space-y-4">
            {recipe.steps.map((step) => (
              <li key={step.step_number} className="flex gap-3">
                <span className="font-semibold text-muted-foreground shrink-0 w-6 text-right">
                  {step.step_number}.
                </span>
                <p className="text-sm leading-relaxed">{step.instructions}</p>
              </li>
            ))}
          </ol>
        </section>
      )}

      {/* Delete confirmation */}
      <Dialog open={deleteOpen} onOpenChange={setDeleteOpen}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Delete recipe?</DialogTitle>
          </DialogHeader>
          <p className="text-sm text-muted-foreground">
            &ldquo;{recipe.name}&rdquo; will be permanently deleted. This cannot be undone.
          </p>
          <DialogFooter>
            <Button variant="outline" onClick={() => setDeleteOpen(false)}>
              Cancel
            </Button>
            <Button variant="destructive" onClick={handleDelete} disabled={deleting}>
              {deleting ? "Deleting..." : "Delete"}
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </div>
  );
}
