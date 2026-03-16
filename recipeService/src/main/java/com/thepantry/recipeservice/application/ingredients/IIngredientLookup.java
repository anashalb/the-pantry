package com.thepantry.recipeservice.application.ingredients;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface IIngredientLookup {

    Map<UUID, IngredientSummary> findByIds(List<UUID> ids);
}
