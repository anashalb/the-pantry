package com.thepantry.recipeservice.domains;

import com.thepantry.recipeservice.domains.common.TypedIdValueBase;

import java.util.UUID;

public class UserId extends TypedIdValueBase {
    public UserId(UUID value) {
        super(value);
    }
}
