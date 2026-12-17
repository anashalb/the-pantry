package com.thepantry.recipeservice.controllers;

import com.thepantry.recipeservice.application.units.GetUnitsHandler;
import com.thepantry.recipeservice.application.units.UnitDto;
import com.thepantry.recipeservice.controllers.dtos.responses.SuccessResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/units")
public class UnitController {

    private final GetUnitsHandler getUnitsHandler;

    public UnitController(GetUnitsHandler getUnitsHandler) {
        this.getUnitsHandler = getUnitsHandler;
    }

    @GetMapping
    public ResponseEntity<SuccessResponse<List<UnitDto>>> getUnits() {
        return ResponseEntity.ok(new SuccessResponse<>(getUnitsHandler.handle()));
    }
}
