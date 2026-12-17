package com.thepantry.recipeservice.domains;

import com.thepantry.recipeservice.domains.businessRules.*;
import com.thepantry.recipeservice.domains.common.BusinessRuleException;
import com.thepantry.recipeservice.domains.common.DomainModel;
import lombok.Getter;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Getter
public class Recipe extends DomainModel {

    private final RecipeId recipeId;

    /** The user who created the recipe; null for recipes that predate user accounts. */
    private final UserId createdBy;

    private String name;
    private String description;
    private Duration cookingTimeMinutes;
    private Duration preparationTimeMinutes;
    private Duration readyInTimeMinutes;
    private Short servings;
    private final List<RecipeIngredient> ingredients = new ArrayList<>();
    private final List<RecipeStep> steps = new ArrayList<>();

    private Recipe(RecipeId recipeId, UserId createdBy) {
        this.recipeId = recipeId;
        this.createdBy = createdBy;
    }

    /**
     * Creates a new recipe, checking every business rule.
     */
    public static Recipe create(
            String name,
            String description,
            Duration cookingTimeMinutes,
            Duration preparationTimeMinutes,
            Duration readyInTimeMinutes,
            Short servings,
            List<RecipeIngredient> ingredients,
            List<RecipeStep> steps,
            UserId createdBy
    ) throws BusinessRuleException {

        Recipe recipe = new Recipe(new RecipeId(), createdBy);
        recipe.update(
                name,
                description,
                cookingTimeMinutes,
                preparationTimeMinutes,
                readyInTimeMinutes,
                servings,
                ingredients,
                steps);
        return recipe;
    }

    /**
     * Rebuilds a recipe from stored state. Rules are not re-checked: the state was valid when it
     * was saved, and a rule that has since become stricter must not make old recipes unreadable.
     */
    public static Recipe reconstitute(
            RecipeId recipeId,
            UserId createdBy,
            String name,
            String description,
            Duration cookingTimeMinutes,
            Duration preparationTimeMinutes,
            Duration readyInTimeMinutes,
            Short servings,
            List<RecipeIngredient> ingredients,
            List<RecipeStep> steps
    ) {
        Recipe recipe = new Recipe(recipeId, createdBy);
        recipe.name = name;
        recipe.description = description;
        recipe.cookingTimeMinutes = cookingTimeMinutes;
        recipe.preparationTimeMinutes = preparationTimeMinutes;
        recipe.readyInTimeMinutes = readyInTimeMinutes;
        recipe.servings = servings;
        recipe.ingredients.addAll(ingredients);
        recipe.steps.addAll(steps);
        return recipe;
    }

    /**
     * Replaces the recipe's details, checking every business rule. Its id and creator never change.
     * If a rule is broken the recipe may be left partly updated and must be discarded, not saved.
     */
    public void update(
            String name,
            String description,
            Duration cookingTimeMinutes,
            Duration preparationTimeMinutes,
            Duration readyInTimeMinutes,
            Short servings,
            List<RecipeIngredient> ingredients,
            List<RecipeStep> steps
    ) throws BusinessRuleException {
        setName(name);
        setDescription(description);
        setCookingTimeMinutes(cookingTimeMinutes);
        setPreparationTimeMinutes(preparationTimeMinutes);
        setReadyInTimeMinutes(readyInTimeMinutes);
        setServings(servings);

        this.ingredients.clear();
        this.ingredients.addAll(ingredients);
        this.steps.clear();
        this.steps.addAll(steps);
    }

    /**
     * Returns this recipe adjusted to feed a different number of people: every ingredient
     * quantity is multiplied by {@code targetServings / servings}. Times and steps are kept,
     * since they do not scale predictably. This recipe is not changed.
     */
    public Recipe scaledTo(short targetServings) throws BusinessRuleException {
        checkRule(new RecipeMustHaveServingsToBeScaled(servings));
        checkRule(new ServingsMustBeAtLeastOne(targetServings));

        double factor = (double) targetServings / servings;
        List<RecipeIngredient> scaledIngredients = ingredients.stream()
                .map(ingredient -> ingredient.scaledBy(factor))
                .toList();

        return reconstitute(
                recipeId,
                createdBy,
                name,
                description,
                cookingTimeMinutes,
                preparationTimeMinutes,
                readyInTimeMinutes,
                targetServings,
                scaledIngredients,
                steps);
    }

    /**
     * Whether the given user created this recipe. Recipes without a creator belong to no one.
     */
    public boolean isOwnedBy(UserId userId) {
        return createdBy != null && createdBy.equals(userId);
    }

    private void setName(String name) throws BusinessRuleException {
        checkRule(new RecipeNameLengthShouldBeAtLeastThreeChars(name));
        this.name = name;
    }

    private void setDescription(String description) throws BusinessRuleException {
        checkRule(new RecipeDescriptionLengthShouldBeAtLeastThreeChars(description));
        this.description = description;
    }

    private void setServings(Short servings) throws BusinessRuleException {
        checkRule(new ServingsMustBeAtLeastOne(servings));
        this.servings = servings;
    }

    private void setPreparationTimeMinutes(Duration preparationTimeMinutes) throws BusinessRuleException {
        checkRule(new PreparationTimeMustBeAtLeastOneMinute(preparationTimeMinutes));
        this.preparationTimeMinutes = preparationTimeMinutes;
    }

    private void setCookingTimeMinutes(Duration cookingTimeMinutes) throws BusinessRuleException {
        checkRule(new CookingTimeMustBeAtLeastOneMinute(cookingTimeMinutes));
        this.cookingTimeMinutes = cookingTimeMinutes;
    }

    private void setReadyInTimeMinutes(Duration readyInTimeMinutes) throws BusinessRuleException {
        checkRule(new ReadyInTimeMustBeAtLeastOneMinute(readyInTimeMinutes));
        this.readyInTimeMinutes = readyInTimeMinutes;
    }

    public List<RecipeIngredient> getIngredients() {
        return Collections.unmodifiableList(ingredients);
    }

    public List<RecipeStep> getSteps() {
        return Collections.unmodifiableList(steps);
    }
}
