package com.thepantry.recipeservice.application.ingredients.createIngredient;

import com.thepantry.recipeservice.application.ingredients.IIngredientRepository;
import com.thepantry.recipeservice.domains.IUnitConfiguration;
import com.thepantry.recipeservice.domains.common.BusinessRuleException;
import com.thepantry.recipeservice.infrastructure.units.UnitConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CreateIngredientHandlerTests {

    private final IUnitConfiguration unitConfiguration = new UnitConfiguration();
    private CreateIngredientHandler handler;

    @Mock
    private IIngredientRepository ingredientRepository;

    @BeforeEach
    void setUp() {
        handler = new CreateIngredientHandler(ingredientRepository, unitConfiguration);
    }

    @Test
    void handle_ShouldCreateIngredient_WhenRequestIsValid() throws BusinessRuleException {
        UUID expectedId = UUID.randomUUID();
        when(ingredientRepository.saveIfAbsent(any())).thenReturn(expectedId);

        CreateIngredientDto result = handler.handle(new CreateIngredientRequest("Salt", "g"));

        assertNotNull(result);
        assertNotNull(result.ingredientId());
        verify(ingredientRepository, times(1)).saveIfAbsent(any());
    }

    @Test
    void handle_ShouldGiveDifferentSpellingsOfAnIngredientTheSameId() throws BusinessRuleException {
        when(ingredientRepository.saveIfAbsent(any()))
                .thenAnswer(invocation -> invocation.<com.thepantry.recipeservice.domains.Ingredient>getArgument(0)
                        .getId().getValue());

        UUID first = handler.handle(new CreateIngredientRequest("Tomato", "g")).ingredientId();
        UUID second = handler.handle(new CreateIngredientRequest("  tomatoes ", "kg")).ingredientId();

        assertEquals(first, second);
    }

    @Test
    void handle_ShouldThrowBusinessRuleException_WhenNameIsTooShort() {
        assertThrows(BusinessRuleException.class,
                () -> handler.handle(new CreateIngredientRequest("AB", "g")));

        verify(ingredientRepository, never()).saveIfAbsent(any());
    }

    @Test
    void handle_ShouldThrowBusinessRuleException_WhenMeasurementUnitIsInvalid() {
        assertThrows(BusinessRuleException.class,
                () -> handler.handle(new CreateIngredientRequest("Salt", "invalid_unit")));

        verify(ingredientRepository, never()).saveIfAbsent(any());
    }
}
