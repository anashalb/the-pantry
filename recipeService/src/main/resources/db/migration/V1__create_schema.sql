-- Baseline schema. Never edit an applied migration: add a new V<n>__ file instead.

CREATE SCHEMA IF NOT EXISTS recipes;
CREATE SCHEMA IF NOT EXISTS categories;

CREATE TABLE categories.category (
    id          SERIAL PRIMARY KEY,
    name        VARCHAR(50) NOT NULL,
    description TEXT
);

CREATE TABLE recipes.recipe (
    id                       BIGSERIAL PRIMARY KEY,
    recipe_id                UUID         NOT NULL UNIQUE,
    created_by               UUID,
    name                     VARCHAR(100) NOT NULL,
    description              VARCHAR(500),
    servings                 SMALLINT,
    cooking_time_minutes     BIGINT,
    ready_in_time_minutes    BIGINT,
    preparation_time_minutes BIGINT,
    created_at               TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at               TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX recipe_created_by_idx ON recipes.recipe (created_by);

-- measurement_unit holds a unit short name; the valid list lives in UnitConfiguration
CREATE TABLE recipes.ingredient (
    id               SERIAL PRIMARY KEY,
    ingredient_id    UUID         NOT NULL UNIQUE,
    name             VARCHAR(100) NOT NULL,
    measurement_unit VARCHAR(255) NOT NULL
);

CREATE TABLE recipes.recipe_ingredient (
    id                 BIGSERIAL PRIMARY KEY,
    recipe_id          BIGINT           NOT NULL REFERENCES recipes.recipe (id) ON DELETE CASCADE,
    ingredient_id      UUID             NOT NULL,
    quantity           DOUBLE PRECISION NOT NULL,
    preparation_method VARCHAR(256),
    measurement_unit   VARCHAR(255)     NOT NULL
);

CREATE INDEX recipe_ingredient_recipe_id_idx ON recipes.recipe_ingredient (recipe_id);

CREATE TABLE recipes.recipe_step (
    id           BIGSERIAL PRIMARY KEY,
    recipe_id    BIGINT  NOT NULL REFERENCES recipes.recipe (id) ON DELETE CASCADE,
    step_number  INTEGER NOT NULL,
    instructions TEXT    NOT NULL
);

CREATE INDEX recipe_step_recipe_id_idx ON recipes.recipe_step (recipe_id);
