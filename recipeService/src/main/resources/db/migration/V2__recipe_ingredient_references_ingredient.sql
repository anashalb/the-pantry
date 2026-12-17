-- A recipe can only use ingredients that exist, and an ingredient in use cannot be deleted.
ALTER TABLE recipes.recipe_ingredient
    ADD CONSTRAINT recipe_ingredient_ingredient_fk
        FOREIGN KEY (ingredient_id) REFERENCES recipes.ingredient (ingredient_id);

CREATE INDEX recipe_ingredient_ingredient_id_idx ON recipes.recipe_ingredient (ingredient_id);
