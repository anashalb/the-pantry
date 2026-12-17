package com.thepantry.recipeservice.infrastructure.ingredients;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "ingredient", schema = "recipes")
public class IngredientEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Integer id;

    @Column(name = "ingredient_id", nullable = false, unique = true)
    private UUID ingredientId;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    /** Short name of the default unit, validated by the domain against IUnitConfiguration. */
    @Column(name = "measurement_unit", nullable = false)
    private String measurementUnit;
}
