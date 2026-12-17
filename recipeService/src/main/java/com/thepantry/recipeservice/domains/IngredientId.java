package com.thepantry.recipeservice.domains;

import com.thepantry.recipeservice.domains.common.TypedIdValueBase;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

public class IngredientId extends TypedIdValueBase {
    public IngredientId(UUID value) {
        super(value);
    }

    /**
     * An ingredient is identified by what it is called: every spelling that normalizes to the
     * same name ("Tomatoes", " tomato ") yields the same id, so it is stored only once.
     */
    public static IngredientId fromName(String name) {
        String key = Ingredient.normalizeName(name);
        return new IngredientId(UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8)));
    }
}
