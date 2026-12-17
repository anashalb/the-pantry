"use client";

import { useState } from "react";
import { toast } from "sonner";
import { useRouter } from "next/navigation";
import { api } from "@/lib/api";
import type { RecipeDetailsDto, RecipeRequest } from "@/lib/types";
import { useUnits } from "@/hooks/use-units";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Textarea } from "@/components/ui/textarea";
import { Label } from "@/components/ui/label";
import { Separator } from "@/components/ui/separator";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@/components/ui/select";
import { CreateIngredientDialog } from "@/components/create-ingredient-dialog";

interface IngredientRow {
  ingredient_id: string;
  ingredient_name: string;
  quantity: number | "";
  measurement_unit: string;
  preparation_method: string;
}

interface StepRow {
  instructions: string;
}

interface Props {
  initial?: RecipeDetailsDto;
  recipeId?: string;
}

function emptyIngredient(): IngredientRow {
  return {
    ingredient_id: "",
    ingredient_name: "",
    quantity: "",
    measurement_unit: "",
    preparation_method: "",
  };
}

export function RecipeForm({ initial, recipeId }: Props) {
  const router = useRouter();
  const { units } = useUnits();
  const isEdit = !!recipeId;

  const [name, setName] = useState(initial?.name ?? "");
  const [description, setDescription] = useState(initial?.description ?? "");
  const [cookingTime, setCookingTime] = useState<number | "">(initial?.cooking_time_minutes ?? "");
  const [prepTime, setPrepTime] = useState<number | "">(initial?.preparation_time_minutes ?? "");
  const [readyTime, setReadyTime] = useState<number | "">(initial?.ready_in_time_minutes ?? "");
  const [servings, setServings] = useState<number | "">(initial?.servings ?? "");
  const [ingredients, setIngredients] = useState<IngredientRow[]>(
    initial?.ingredients?.map((i) => ({
      ingredient_id: i.ingredient_id,
      ingredient_name: i.ingredient_name,
      quantity: i.quantity,
      measurement_unit: i.measurement_unit,
      preparation_method: i.preparation_method,
    })) ?? [emptyIngredient()]
  );
  const [steps, setSteps] = useState<StepRow[]>(
    initial?.steps?.map((s) => ({ instructions: s.instructions })) ?? [
      { instructions: "" },
    ]
  );
  const [loading, setLoading] = useState(false);
  const [ingredientDialogOpen, setIngredientDialogOpen] = useState(false);
  const [pendingIngredientIndex, setPendingIngredientIndex] = useState<number | null>(null);

  // --- Ingredient rows ---
  function updateIngredient<K extends keyof IngredientRow>(
    index: number,
    field: K,
    value: IngredientRow[K]
  ) {
    setIngredients((prev) => {
      const next = [...prev];
      next[index] = { ...next[index], [field]: value };
      return next;
    });
  }

  function addIngredient() {
    setIngredients((prev) => [...prev, emptyIngredient()]);
  }

  function removeIngredient(index: number) {
    setIngredients((prev) => prev.filter((_, i) => i !== index));
  }

  function openNewIngredientFor(index: number) {
    setPendingIngredientIndex(index);
    setIngredientDialogOpen(true);
  }

  function handleIngredientCreated(ingredientId: string, ingredientName: string) {
    if (pendingIngredientIndex !== null) {
      setIngredients((prev) => {
        const next = [...prev];
        next[pendingIngredientIndex] = {
          ...next[pendingIngredientIndex],
          ingredient_id: ingredientId,
          ingredient_name: ingredientName,
        };
        return next;
      });
    }
    setPendingIngredientIndex(null);
  }

  // --- Step rows ---
  function updateStep(index: number, value: string) {
    setSteps((prev) => {
      const next = [...prev];
      next[index] = { instructions: value };
      return next;
    });
  }

  function addStep() {
    setSteps((prev) => [...prev, { instructions: "" }]);
  }

  function removeStep(index: number) {
    setSteps((prev) => prev.filter((_, i) => i !== index));
  }

  // --- Submit ---
  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();

    const body: RecipeRequest = {
      name,
      description,
      cooking_time_minutes: Number(cookingTime) || 0,
      preparation_time_minutes: Number(prepTime) || 0,
      ready_in_time_minutes: Number(readyTime) || 0,
      servings: Number(servings) || 1,
      ingredients: ingredients
        .filter((i) => i.ingredient_id)
        .map((i) => ({
          ingredient_id: i.ingredient_id,
          quantity: Number(i.quantity) || 0,
          measurement_unit: i.measurement_unit,
          preparation_method: i.preparation_method,
        })),
      steps: steps
        .filter((s) => s.instructions.trim())
        .map((s) => ({ instructions: s.instructions })),
    };

    setLoading(true);
    try {
      if (isEdit) {
        await api.recipes.update(recipeId!, body);
        toast.success("Recipe updated!");
        router.push(`/recipes/${recipeId}`);
      } else {
        const result = await api.recipes.create(body);
        toast.success("Recipe created!");
        router.push(`/recipes/${result.recipe_id}`);
      }
    } catch (err) {
      toast.error(err instanceof Error ? err.message : "Something went wrong");
    } finally {
      setLoading(false);
    }
  }

  return (
    <>
      <form onSubmit={handleSubmit} className="space-y-8">
        {/* Basic info */}
        <section className="space-y-4">
          <h2 className="font-semibold text-base">Basic Info</h2>
          <div className="space-y-2">
            <Label htmlFor="name">Name *</Label>
            <Input
              id="name"
              value={name}
              onChange={(e) => setName(e.target.value)}
              placeholder="e.g. Classic Spaghetti Carbonara"
              required
            />
          </div>
          <div className="space-y-2">
            <Label htmlFor="description">Description</Label>
            <Textarea
              id="description"
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              placeholder="A short description of the recipe"
              rows={3}
            />
          </div>
          <div className="grid grid-cols-2 gap-4 sm:grid-cols-4">
            <div className="space-y-2">
              <Label htmlFor="prep-time">Prep time (min)</Label>
              <Input
                id="prep-time"
                type="number"
                min={0}
                value={prepTime}
                onChange={(e) => setPrepTime(e.target.value === "" ? "" : Number(e.target.value))}
              />
            </div>
            <div className="space-y-2">
              <Label htmlFor="cook-time">Cook time (min)</Label>
              <Input
                id="cook-time"
                type="number"
                min={0}
                value={cookingTime}
                onChange={(e) => setCookingTime(e.target.value === "" ? "" : Number(e.target.value))}
              />
            </div>
            <div className="space-y-2">
              <Label htmlFor="ready-time">Ready in (min)</Label>
              <Input
                id="ready-time"
                type="number"
                min={0}
                value={readyTime}
                onChange={(e) => setReadyTime(e.target.value === "" ? "" : Number(e.target.value))}
              />
            </div>
            <div className="space-y-2">
              <Label htmlFor="servings">Servings</Label>
              <Input
                id="servings"
                type="number"
                min={1}
                value={servings}
                onChange={(e) => setServings(e.target.value === "" ? "" : Number(e.target.value))}
              />
            </div>
          </div>
        </section>

        <Separator />

        {/* Ingredients */}
        <section className="space-y-4">
          <h2 className="font-semibold text-base">Ingredients</h2>
          <div className="space-y-3">
            {ingredients.map((ing, i) => (
              <div key={i} className="grid gap-2 grid-cols-12 items-start">
                {/* Ingredient name / ID */}
                <div className="col-span-12 sm:col-span-3 space-y-1">
                  {i === 0 && <Label className="text-xs text-muted-foreground">Ingredient</Label>}
                  <div className="flex gap-1">
                    <Input
                      placeholder="Name"
                      value={ing.ingredient_name}
                      readOnly
                      className="flex-1 text-sm"
                    />
                    <Button
                      type="button"
                      size="sm"
                      variant="outline"
                      onClick={() => openNewIngredientFor(i)}
                      title="Create new ingredient"
                      className="px-2 shrink-0"
                    >
                      +
                    </Button>
                  </div>
                  {ing.ingredient_id && (
                    <p className="text-xs text-muted-foreground truncate">{ing.ingredient_id}</p>
                  )}
                </div>
                {/* Quantity */}
                <div className="col-span-4 sm:col-span-2 space-y-1">
                  {i === 0 && <Label className="text-xs text-muted-foreground">Qty</Label>}
                  <Input
                    type="number"
                    min={0}
                    step="any"
                    placeholder="1"
                    value={ing.quantity}
                    onChange={(e) =>
                      updateIngredient(
                        i,
                        "quantity",
                        e.target.value === "" ? "" : Number(e.target.value)
                      )
                    }
                    className="text-sm"
                  />
                </div>
                {/* Unit */}
                <div className="col-span-4 sm:col-span-3 space-y-1">
                  {i === 0 && <Label className="text-xs text-muted-foreground">Unit</Label>}
                  <Select
                    value={ing.measurement_unit}
                    onValueChange={(v) => updateIngredient(i, "measurement_unit", v)}
                  >
                    <SelectTrigger className="text-sm">
                      <SelectValue placeholder="Unit" />
                    </SelectTrigger>
                    <SelectContent>
                      {units.map((u) => (
                        <SelectItem key={u.short_name} value={u.short_name}>{u.short_name}</SelectItem>
                      ))}
                    </SelectContent>
                  </Select>
                </div>
                {/* Prep method */}
                <div className="col-span-3 sm:col-span-3 space-y-1">
                  {i === 0 && <Label className="text-xs text-muted-foreground">Prep</Label>}
                  <Input
                    placeholder="e.g. diced"
                    value={ing.preparation_method}
                    onChange={(e) => updateIngredient(i, "preparation_method", e.target.value)}
                    className="text-sm"
                  />
                </div>
                {/* Remove */}
                <div className={`col-span-1 flex items-end pb-0.5 ${i === 0 ? "pt-5" : ""}`}>
                  <Button
                    type="button"
                    size="sm"
                    variant="ghost"
                    className="text-muted-foreground hover:text-destructive px-1"
                    onClick={() => removeIngredient(i)}
                    disabled={ingredients.length === 1}
                  >
                    ✕
                  </Button>
                </div>
              </div>
            ))}
          </div>
          <Button type="button" variant="outline" size="sm" onClick={addIngredient}>
            + Add ingredient
          </Button>
        </section>

        <Separator />

        {/* Steps */}
        <section className="space-y-4">
          <h2 className="font-semibold text-base">Steps</h2>
          <div className="space-y-3">
            {steps.map((step, i) => (
              <div key={i} className="flex gap-2 items-start">
                <span className="mt-2 text-sm font-medium text-muted-foreground w-6 shrink-0 text-right">
                  {i + 1}.
                </span>
                <Textarea
                  value={step.instructions}
                  onChange={(e) => updateStep(i, e.target.value)}
                  placeholder={`Step ${i + 1} instructions`}
                  rows={2}
                  className="flex-1 text-sm"
                />
                <Button
                  type="button"
                  size="sm"
                  variant="ghost"
                  className="mt-1 text-muted-foreground hover:text-destructive px-1"
                  onClick={() => removeStep(i)}
                  disabled={steps.length === 1}
                >
                  ✕
                </Button>
              </div>
            ))}
          </div>
          <Button type="button" variant="outline" size="sm" onClick={addStep}>
            + Add step
          </Button>
        </section>

        <div className="flex gap-3 pt-2">
          <Button type="submit" disabled={loading}>
            {loading ? "Saving..." : isEdit ? "Save changes" : "Create recipe"}
          </Button>
          <Button
            type="button"
            variant="outline"
            onClick={() => router.back()}
          >
            Cancel
          </Button>
        </div>
      </form>

      <CreateIngredientDialog
        open={ingredientDialogOpen}
        onOpenChange={setIngredientDialogOpen}
        onCreated={handleIngredientCreated}
      />
    </>
  );
}
