package com.thepantry.recipeservice.domains.businessRules;

import com.thepantry.recipeservice.domains.IUnitConfiguration;
import com.thepantry.recipeservice.domains.common.IBusinessRule;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

// Codes are part of the API contract: changing one here is a breaking change for clients
class BusinessRuleCodesTests {

    @Test
    void everyRule_ShouldExposeItsPublishedCode() {
        Map<IBusinessRule, String> expected = new LinkedHashMap<>();
        expected.put(new RecipeNameLengthShouldBeAtLeastThreeChars("ab"), "RECIPE_NAME_TOO_SHORT");
        expected.put(new RecipeDescriptionLengthShouldBeAtLeastThreeChars("ab"), "RECIPE_DESCRIPTION_TOO_SHORT");
        expected.put(new CookingTimeMustBeAtLeastOneMinute(Duration.ZERO), "COOKING_TIME_TOO_SHORT");
        expected.put(new PreparationTimeMustBeAtLeastOneMinute(Duration.ZERO), "PREPARATION_TIME_TOO_SHORT");
        expected.put(new ReadyInTimeMustBeAtLeastOneMinute(Duration.ZERO), "READY_IN_TIME_TOO_SHORT");
        expected.put(new ServingsMustBeAtLeastOne((short) 0), "SERVINGS_TOO_FEW");
        expected.put(new RecipeStepInstructionsMustBeAtLeastThreeChars("ab"), "STEP_INSTRUCTIONS_TOO_SHORT");
        expected.put(new RecipeIngredientQuantityShouldBeMoreThanZero(0), "INGREDIENT_QUANTITY_NOT_POSITIVE");
        expected.put(new IngredientNameMustBeAtLeastThreeChars("ab"), "INGREDIENT_NAME_TOO_SHORT");
        expected.put(new MeasurementUnitShouldBeValid("shoes", mock(IUnitConfiguration.class)), "INVALID_MEASUREMENT_UNIT");
        expected.put(new UnitsMustBeConvertible("g", "ml", mock(IUnitConfiguration.class)), "UNITS_NOT_CONVERTIBLE");
        expected.put(new RecipeMustHaveServingsToBeScaled(null), "RECIPE_SERVINGS_UNKNOWN");
        expected.put(new EmailMustBeValid("nope"), "INVALID_EMAIL");
        expected.put(new PasswordMustBeAtLeastEightChars("short"), "PASSWORD_TOO_SHORT");
        expected.put(new PasswordMustBeAtMostSeventyTwoBytes("x"), "PASSWORD_TOO_LONG");

        expected.forEach((rule, code) -> assertEquals(code, rule.getCode(), rule.getClass().getSimpleName()));
        assertEquals(expected.size(), expected.values().stream().distinct().count(), "Rule codes must be unique");
    }
}
