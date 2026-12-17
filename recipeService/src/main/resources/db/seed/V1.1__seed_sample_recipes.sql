-- Sample data for local development (dev and docker profiles only; never loaded in tests).
-- Ingredient ids are the name-based UUIDs the application derives from the ingredient name.

INSERT INTO recipes.ingredient (ingredient_id, name, measurement_unit)
VALUES
    ('236eb95c-2806-36c7-91a7-7068c8af5c70', 'lamb', 'g'),
    ('623fcd37-61e7-3c71-ac77-84cc058e9dc9', 'yogurt', 'l'),
    ('1e413f2b-cf14-389b-9ce4-169b32fc1082', 'bulgur', 'g'),
    ('9ac7c6b4-bdbe-3925-8e3f-68e6afe5efe9', 'cumin', 'tbsp'),
    ('34902903-de8d-3fee-8e6a-fe868982f0dd', 'beef', 'g'),
    ('ad74d421-29e7-3865-abc3-507a484d3bb2', 'parsley', 'tbsp'),
    ('006f8789-2f47-3f9a-a60f-a5ed01a440fb', 'tomato', 'l');

INSERT INTO recipes.recipe (recipe_id, name, description, cooking_time_minutes, preparation_time_minutes,
                            ready_in_time_minutes, servings, created_by)
VALUES ('e183275b-3653-4ba6-be4e-19e2f9afae4b', 'Kibbeh Labaniyeh',
        'A yogurt-based kibbeh dish made of bulgur, minced meat, and aromatic spices, cooked in a creamy laban (yogurt) sauce.',
        30, 60, 90, 6, 'e183275b-3653-4ba6-be4e-19e2f9afae4b'),
       ('b183275b-3653-4ba6-be4e-19e2f9afae4b', 'Dawood Basha',
        'A Middle Eastern dish featuring spiced meatballs in a rich tomato broth, often served with rice or bread.',
        40, 20, 60, 4, 'e183275b-3653-4ba6-be4e-19e2f9afae4b');

INSERT INTO recipes.recipe_ingredient (recipe_id, ingredient_id, quantity, measurement_unit, preparation_method)
VALUES
    ((SELECT id FROM recipes.recipe WHERE recipe_id = 'e183275b-3653-4ba6-be4e-19e2f9afae4b'), '236eb95c-2806-36c7-91a7-7068c8af5c70', 500, 'g', 'Minced'),
    ((SELECT id FROM recipes.recipe WHERE recipe_id = 'e183275b-3653-4ba6-be4e-19e2f9afae4b'), '623fcd37-61e7-3c71-ac77-84cc058e9dc9', 1, 'l', 'Strained'),
    ((SELECT id FROM recipes.recipe WHERE recipe_id = 'e183275b-3653-4ba6-be4e-19e2f9afae4b'), '1e413f2b-cf14-389b-9ce4-169b32fc1082', 200, 'g', 'Soaked and Drained'),
    ((SELECT id FROM recipes.recipe WHERE recipe_id = 'e183275b-3653-4ba6-be4e-19e2f9afae4b'), '9ac7c6b4-bdbe-3925-8e3f-68e6afe5efe9', 1, 'tbsp', 'Ground'),
    ((SELECT id FROM recipes.recipe WHERE recipe_id = 'b183275b-3653-4ba6-be4e-19e2f9afae4b'), '34902903-de8d-3fee-8e6a-fe868982f0dd', 500, 'g', 'Ground'),
    ((SELECT id FROM recipes.recipe WHERE recipe_id = 'b183275b-3653-4ba6-be4e-19e2f9afae4b'), 'ad74d421-29e7-3865-abc3-507a484d3bb2', 2, 'tbsp', 'Chopped'),
    ((SELECT id FROM recipes.recipe WHERE recipe_id = 'b183275b-3653-4ba6-be4e-19e2f9afae4b'), '006f8789-2f47-3f9a-a60f-a5ed01a440fb', 1, 'l', 'Diced');

INSERT INTO recipes.recipe_step (recipe_id, step_number, instructions)
VALUES
    ((SELECT id FROM recipes.recipe WHERE recipe_id = 'e183275b-3653-4ba6-be4e-19e2f9afae4b'), 1, 'Prepare the kibbeh by mixing bulgur, minced meat, and spices into a smooth dough.'),
    ((SELECT id FROM recipes.recipe WHERE recipe_id = 'e183275b-3653-4ba6-be4e-19e2f9afae4b'), 2, 'Shape the kibbeh into small dumplings and set aside.'),
    ((SELECT id FROM recipes.recipe WHERE recipe_id = 'e183275b-3653-4ba6-be4e-19e2f9afae4b'), 3, 'Heat the laban (strained yogurt) with a bit of flour and egg to prevent curdling.'),
    ((SELECT id FROM recipes.recipe WHERE recipe_id = 'e183275b-3653-4ba6-be4e-19e2f9afae4b'), 4, 'Add the kibbeh dumplings to the simmering yogurt sauce and cook for 20 minutes.'),
    ((SELECT id FROM recipes.recipe WHERE recipe_id = 'b183275b-3653-4ba6-be4e-19e2f9afae4b'), 1, 'Mix ground meat with chopped onions, parsley, and spices. Form into small meatballs.'),
    ((SELECT id FROM recipes.recipe WHERE recipe_id = 'b183275b-3653-4ba6-be4e-19e2f9afae4b'), 2, 'Brown the meatballs in a pan until they develop a crust.'),
    ((SELECT id FROM recipes.recipe WHERE recipe_id = 'b183275b-3653-4ba6-be4e-19e2f9afae4b'), 3, 'In another pan, heat some oil and sauté onions until soft. Add tomato paste and spices.'),
    ((SELECT id FROM recipes.recipe WHERE recipe_id = 'b183275b-3653-4ba6-be4e-19e2f9afae4b'), 4, 'Pour in water or stock and let it simmer before adding the meatballs.'),
    ((SELECT id FROM recipes.recipe WHERE recipe_id = 'b183275b-3653-4ba6-be4e-19e2f9afae4b'), 5, 'Cook on low heat for 20 minutes until the sauce thickens and meatballs are fully cooked.');
