package com.thepantry.recipeservice.domains;

import com.thepantry.recipeservice.domains.common.BusinessRuleException;
import com.thepantry.recipeservice.infrastructure.units.UnitConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;

class IngredientTests {

    private final IUnitConfiguration unitConfiguration = new UnitConfiguration();

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "Tomato            | tomato",
            "  tomatoes        | tomato",
            "TOMATOES          | tomato",
            "Potatoes          | potato",
            "Eggs              | egg",
            "Olive   Oil       | olive oil",
            "olive-oil         | olive oil",
            "Cherry Tomatoes   | cherry tomato",
            "Blueberries       | blueberry",
            "Peaches           | peach",
            "Radishes          | radish",
            "Olives            | olive",
            "Couscous          | couscous",
            "Hummus            | hummus",
            "Watercress        | watercress",
            "Peas              | pea",
            "Salt, sea         | salt sea",
    })
    void normalizeName_ShouldReduceSpellingsToOneKey(String name, String expected) {
        assertEquals(expected, Ingredient.normalizeName(name));
    }

    @Test
    void normalizeName_ShouldBeStable_WhenAppliedToItsOwnResult() {
        for (String name : new String[]{"Tomatoes", "Blueberries", "Molasses", "Peaches", "Glasses"}) {
            String once = Ingredient.normalizeName(name);
            assertEquals(once, Ingredient.normalizeName(once), name);
        }
    }

    @Test
    void create_ShouldGiveTheSameId_ForSpellingsOfTheSameIngredient() {
        Ingredient first = Ingredient.create("Tomato", "g", unitConfiguration);
        Ingredient second = Ingredient.create(" tomatoes", "kg", unitConfiguration);
        Ingredient other = Ingredient.create("Potato", "g", unitConfiguration);

        assertEquals(first.getId(), second.getId());
        assertNotEquals(first.getId(), other.getId());
    }

    @Test
    void create_ShouldKeepTheNameAsWritten() {
        assertEquals("Cherry Tomatoes", Ingredient.create(" Cherry Tomatoes ", "g", unitConfiguration).getName());
    }

    @Test
    void create_ShouldRejectAMissingName() {
        assertThrows(BusinessRuleException.class, () -> Ingredient.create(null, "g", unitConfiguration));
    }
}
