"use client";

import { useEffect, useState, useCallback } from "react";
import { useRouter } from "next/navigation";
import { toast } from "sonner";
import { api } from "@/lib/api";
import type { UserRecipeDto } from "@/lib/types";
import { useUserId } from "@/hooks/use-user-id";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { Badge } from "@/components/ui/badge";
import { Skeleton } from "@/components/ui/skeleton";
import { ImportRecipeDialog } from "@/components/import-recipe-dialog";

const PAGE_SIZE = 12;

function RecipeCard({ recipe, onClick }: { recipe: UserRecipeDto; onClick: () => void }) {
  return (
    <Card className="cursor-pointer hover:shadow-md transition-shadow" onClick={onClick}>
      <CardHeader className="pb-2">
        <CardTitle className="text-base leading-snug">{recipe.name}</CardTitle>
        <CardDescription className="line-clamp-2 text-sm">
          {recipe.description || "No description"}
        </CardDescription>
      </CardHeader>
      <CardContent className="flex flex-wrap gap-1.5 text-xs">
        {recipe.ready_in_time_minutes > 0 && (
          <Badge variant="secondary">⏱ {recipe.ready_in_time_minutes} min</Badge>
        )}
        {recipe.servings > 0 && (
          <Badge variant="secondary">🍽 {recipe.servings} servings</Badge>
        )}
      </CardContent>
    </Card>
  );
}

function LoadingSkeleton() {
  return (
    <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
      {Array.from({ length: 6 }).map((_, i) => (
        <Card key={i}>
          <CardHeader className="pb-2">
            <Skeleton className="h-5 w-3/4" />
            <Skeleton className="h-4 w-full mt-1" />
            <Skeleton className="h-4 w-2/3 mt-1" />
          </CardHeader>
          <CardContent className="flex gap-2">
            <Skeleton className="h-5 w-16" />
            <Skeleton className="h-5 w-16" />
          </CardContent>
        </Card>
      ))}
    </div>
  );
}

export default function HomePage() {
  const router = useRouter();
  const { userId, setUserId } = useUserId();
  const [inputId, setInputId] = useState("");
  const [recipes, setRecipes] = useState<UserRecipeDto[]>([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(false);
  const [importOpen, setImportOpen] = useState(false);

  const fetchRecipes = useCallback(async (uid: string, p: number) => {
    setLoading(true);
    try {
      const result = await api.recipes.list(uid, p, PAGE_SIZE);
      setRecipes(result.items);
      setTotal(result.total);
    } catch (err) {
      toast.error(err instanceof Error ? err.message : "Failed to load recipes");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    if (userId) fetchRecipes(userId, page);
  }, [userId, page, fetchRecipes]);

  function handleSetUserId(e: React.FormEvent) {
    e.preventDefault();
    const trimmed = inputId.trim();
    if (!trimmed) return;
    setUserId(trimmed);
  }

  function handleImported(recipeId: string) {
    router.push(`/recipes/${recipeId}`);
  }

  const totalPages = Math.ceil(total / PAGE_SIZE);

  if (!userId) {
    return (
      <div className="max-w-sm mx-auto mt-16 space-y-4">
        <h1 className="text-2xl font-bold text-center">Welcome to The Pantry</h1>
        <p className="text-muted-foreground text-center text-sm">
          Enter your user ID to get started.
        </p>
        <form onSubmit={handleSetUserId} className="space-y-3">
          <div className="space-y-1.5">
            <Label htmlFor="user-id">User ID (UUID)</Label>
            <Input
              id="user-id"
              placeholder="xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx"
              value={inputId}
              onChange={(e) => setInputId(e.target.value)}
              required
            />
          </div>
          <Button type="submit" className="w-full">
            Get started
          </Button>
        </form>
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between flex-wrap gap-3">
        <div>
          <h1 className="text-2xl font-bold">My Recipes</h1>
          {total > 0 && (
            <p className="text-sm text-muted-foreground">
              {total} recipe{total !== 1 ? "s" : ""}
            </p>
          )}
        </div>
        <div className="flex gap-2">
          <Button variant="outline" onClick={() => setImportOpen(true)}>
            Import from URL
          </Button>
          <Button onClick={() => router.push("/recipes/new")}>+ New Recipe</Button>
        </div>
      </div>

      {loading ? (
        <LoadingSkeleton />
      ) : recipes.length === 0 ? (
        <div className="text-center py-20 text-muted-foreground space-y-2">
          <p className="text-lg">No recipes yet</p>
          <p className="text-sm">Create your first recipe or import one from a URL.</p>
        </div>
      ) : (
        <>
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
            {recipes.map((r) => (
              <RecipeCard
                key={r.recipe_id}
                recipe={r}
                onClick={() => router.push(`/recipes/${r.recipe_id}`)}
              />
            ))}
          </div>

          {totalPages > 1 && (
            <div className="flex items-center justify-center gap-3 pt-4">
              <Button
                variant="outline"
                size="sm"
                onClick={() => setPage((p) => p - 1)}
                disabled={page === 0}
              >
                ← Previous
              </Button>
              <span className="text-sm text-muted-foreground">
                Page {page + 1} of {totalPages}
              </span>
              <Button
                variant="outline"
                size="sm"
                onClick={() => setPage((p) => p + 1)}
                disabled={page >= totalPages - 1}
              >
                Next →
              </Button>
            </div>
          )}
        </>
      )}

      <ImportRecipeDialog
        open={importOpen}
        onOpenChange={setImportOpen}
        onImported={handleImported}
      />
    </div>
  );
}
