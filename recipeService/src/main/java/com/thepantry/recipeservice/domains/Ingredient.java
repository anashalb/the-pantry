package com.thepantry.recipeservice.domains;

import com.thepantry.recipeservice.domains.businessRules.IngredientNameMustBeAtLeastThreeChars;
import com.thepantry.recipeservice.domains.common.BusinessRuleException;
import com.thepantry.recipeservice.domains.common.DomainModel;
import lombok.Getter;

import java.util.Locale;

@Getter
public class Ingredient extends DomainModel {

    private final IngredientId id;
    private final String name;
    private final String measurementUnit;

    private Ingredient(IngredientId id, String name, String measurementUnit) {
        this.id = id;
        this.name = name;
        this.measurementUnit = measurementUnit;
    }

    /** A reference to an existing ingredient by id, without its details. */
    public Ingredient(IngredientId id) {
        this.id = id;
        this.name = null;
        this.measurementUnit = null;
    }

    public static Ingredient create(String name, String measurementUnit, IUnitConfiguration unitConfiguration)
            throws BusinessRuleException {
        checkRule(new IngredientNameMustBeAtLeastThreeChars(name));
        MeasurementUnit.of(measurementUnit, unitConfiguration);
        return new Ingredient(IngredientId.fromName(name), name.trim(), measurementUnit);
    }

    /**
     * Reduces a name to the key used to decide whether two ingredients are the same:
     * lower case, punctuation and extra spaces removed, and the last word made singular
     * by simple English rules. The key is only compared, never shown.
     */
    public static String normalizeName(String name) {
        String cleaned = name.toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{Nd}]+", " ")
                .trim();

        int lastSpace = cleaned.lastIndexOf(' ');
        String head = cleaned.substring(0, lastSpace + 1);
        String lastWord = cleaned.substring(lastSpace + 1);
        return head + singular(lastWord);
    }

    private static String singular(String word) {
        if (word.length() <= 3) {
            return word;
        }
        if (word.endsWith("ies")) {
            return word.substring(0, word.length() - 3) + "y";
        }
        if (word.endsWith("oes")
                || word.endsWith("ches") || word.endsWith("shes")
                || word.endsWith("sses") || word.endsWith("xes") || word.endsWith("zes")) {
            return word.substring(0, word.length() - 2);
        }
        if (word.endsWith("ss") || word.endsWith("us") || word.endsWith("is")) {
            return word;
        }
        if (word.endsWith("s")) {
            return word.substring(0, word.length() - 1);
        }
        return word;
    }
}
