package com.thepantry.recipeservice.application.recipes.importRecipeFromUrl;

import com.thepantry.recipeservice.application.common.ITransactionRunner;
import com.thepantry.recipeservice.application.ingredients.IIngredientRepository;
import com.thepantry.recipeservice.application.recipes.IRecipeRepository;
import com.thepantry.recipeservice.application.recipes.upsertRecipe.UpsertRecipeDto;
import com.thepantry.recipeservice.domains.IUnitConfiguration;
import com.thepantry.recipeservice.domains.Recipe;
import com.thepantry.recipeservice.domains.UserId;
import com.thepantry.recipeservice.domains.common.BusinessRuleException;
import com.thepantry.recipeservice.infrastructure.units.UnitConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ImportRecipeFromUrlHandlerTests {

    private final IUnitConfiguration unitConfiguration = new UnitConfiguration();

    @Mock
    private IRecipeExtractor recipeExtractor;

    @Mock
    private IRecipeRepository recipeRepository;

    @Mock
    private IIngredientRepository ingredientRepository;

    // Runs the work directly and counts how many units of work were started
    private final List<Object> transactions = new java.util.ArrayList<>();
    private final ITransactionRunner transactionRunner = new ITransactionRunner() {
        @Override
        public <T> T inTransaction(java.util.function.Supplier<T> work) {
            transactions.add(work);
            return work.get();
        }
    };

    private final UserId userId = new UserId(UUID.randomUUID());

    private ImportRecipeFromUrlHandler handler;

    private ExtractedRecipeData validExtractedData;

    @BeforeEach
    void setUp() {
        handler = new ImportRecipeFromUrlHandler(recipeExtractor, recipeRepository, ingredientRepository, unitConfiguration, transactionRunner);

        validExtractedData = new ExtractedRecipeData(
                "Spaghetti Bolognese",
                "A classic Italian pasta dish",
                30L,
                15L,
                45L,
                (short) 4,
                List.of(
                        new ExtractedIngredient("spaghetti", 400.0, "g", ""),
                        new ExtractedIngredient("ground beef", 500.0, "g", ""),
                        new ExtractedIngredient("olive oil", 2.0, "tbsp", "")
                ),
                List.of(
                        "Boil salted water and cook spaghetti until al dente.",
                        "Brown the ground beef in olive oil over medium heat.",
                        "Combine sauce with pasta and serve immediately."
                )
        );
    }

    @Test
    void handle_ShouldCreateRecipeAndReturnDto_WhenExtractionSucceeds()
            throws RecipeExtractionException, BusinessRuleException {
        UUID expectedId = UUID.randomUUID();
        when(recipeExtractor.extract(any())).thenReturn(validExtractedData);
        when(recipeRepository.createRecipe(any(Recipe.class))).thenReturn(expectedId);

        UpsertRecipeDto result = handler.handle(new ImportRecipeFromUrlRequest("https://example.com/recipe"), userId);

        assertNotNull(result);
        assertEquals(expectedId, result.recipeId());
        verify(recipeRepository, times(1)).createRecipe(argThat(recipe -> userId.equals(recipe.getCreatedBy())));
    }

    @Test
    void handle_ShouldSaveIngredientsAndRecipeInOneTransaction_AfterExtraction()
            throws RecipeExtractionException, BusinessRuleException {
        when(recipeExtractor.extract(any())).thenAnswer(invocation -> {
            assertTrue(transactions.isEmpty(), "Extraction must run outside the transaction");
            return validExtractedData;
        });
        when(recipeRepository.createRecipe(any(Recipe.class))).thenReturn(UUID.randomUUID());

        handler.handle(new ImportRecipeFromUrlRequest("https://example.com/recipe"), userId);

        assertEquals(1, transactions.size());
        verify(ingredientRepository, times(3)).saveIfAbsent(any());
        verify(recipeRepository, times(1)).createRecipe(any(Recipe.class));
    }

    @Test
    void handle_ShouldUseNameBasedIngredientIds_ForSameIngredientName()
            throws RecipeExtractionException, BusinessRuleException {
        UUID capturedId1 = null;
        UUID capturedId2 = null;

        // Deterministic UUID from "spaghetti"
        UUID expectedIngredientId = UUID.nameUUIDFromBytes(
                "spaghetti".getBytes(java.nio.charset.StandardCharsets.UTF_8));

        when(recipeExtractor.extract(any())).thenReturn(validExtractedData);
        when(recipeRepository.createRecipe(any(Recipe.class))).thenAnswer(invocation -> {
            Recipe recipe = invocation.getArgument(0);
            // First ingredient should have deterministic UUID from "spaghetti"
            assertEquals(expectedIngredientId,
                    recipe.getIngredients().get(0).getIngredient().getId().getValue());
            return UUID.randomUUID();
        });

        handler.handle(new ImportRecipeFromUrlRequest("https://example.com/recipe"), userId);

        verify(recipeRepository, times(1)).createRecipe(any(Recipe.class));
    }

    @Test
    void handle_ShouldPropagateRecipeExtractionException_WhenExtractorFails()
            throws RecipeExtractionException {
        when(recipeExtractor.extract(any()))
                .thenThrow(new RecipeExtractionException("Failed to fetch URL"));

        assertThrows(RecipeExtractionException.class,
                () -> handler.handle(new ImportRecipeFromUrlRequest("https://example.com/recipe"), userId));

        verify(recipeRepository, never()).createRecipe(any());
    }

    @Test
    void handle_ShouldThrowBusinessRuleException_WhenExtractedDataViolatesRule()
            throws RecipeExtractionException {
        ExtractedRecipeData invalidData = new ExtractedRecipeData(
                "Ab", // too short — violates RecipeNameLengthShouldBeAtLeastThreeChars
                "A classic Italian pasta dish",
                30L, 15L, 45L,
                (short) 4,
                List.of(new ExtractedIngredient("spaghetti", 400.0, "g", "")),
                List.of("Boil salted water and cook spaghetti until al dente.")
        );

        when(recipeExtractor.extract(any())).thenReturn(invalidData);

        assertThrows(BusinessRuleException.class,
                () -> handler.handle(new ImportRecipeFromUrlRequest("https://example.com/recipe"), userId));

        verify(recipeRepository, never()).createRecipe(any());
    }

    @Test
    void handle_ShouldThrowBusinessRuleException_WhenExtractedIngredientHasInvalidUnit()
            throws RecipeExtractionException {
        ExtractedRecipeData dataWithInvalidUnit = new ExtractedRecipeData(
                "Spaghetti Bolognese",
                "A classic Italian pasta dish",
                30L, 15L, 45L,
                (short) 4,
                List.of(new ExtractedIngredient("spaghetti", 400.0, "invalid_unit", "")),
                List.of("Boil salted water and cook spaghetti until al dente.")
        );

        when(recipeExtractor.extract(any())).thenReturn(dataWithInvalidUnit);

        assertThrows(BusinessRuleException.class,
                () -> handler.handle(new ImportRecipeFromUrlRequest("https://example.com/recipe"), userId));

        verify(recipeRepository, never()).createRecipe(any());
    }

    @Test
    void handle_ShouldThrowBusinessRuleException_WhenExtractedIngredientHasZeroQuantity()
            throws RecipeExtractionException {
        ExtractedRecipeData dataWithZeroQuantity = new ExtractedRecipeData(
                "Spaghetti Bolognese",
                "A classic Italian pasta dish",
                30L, 15L, 45L,
                (short) 4,
                List.of(new ExtractedIngredient("spaghetti", 0.0, "g", "")),
                List.of("Boil salted water and cook spaghetti until al dente.")
        );

        when(recipeExtractor.extract(any())).thenReturn(dataWithZeroQuantity);

        assertThrows(BusinessRuleException.class,
                () -> handler.handle(new ImportRecipeFromUrlRequest("https://example.com/recipe"), userId));

        verify(recipeRepository, never()).createRecipe(any());
    }

    @Test
    void handle_ShouldStoreAnIngredientOnce_WhenItIsListedUnderDifferentSpellings()
            throws RecipeExtractionException {
        ExtractedRecipeData data = new ExtractedRecipeData(
                "Tomato Salad",
                "A salad with a lot of tomato",
                30L, 15L, 45L,
                (short) 4,
                List.of(
                        new ExtractedIngredient("Tomatoes", 4.0, "piece", "sliced"),
                        new ExtractedIngredient("tomato", 200.0, "g", "diced"),
                        new ExtractedIngredient("Olive Oil", 2.0, "tbsp", "")),
                List.of("Combine everything and serve.")
        );
        when(recipeExtractor.extract(any())).thenReturn(data);
        when(recipeRepository.createRecipe(any(Recipe.class))).thenAnswer(invocation -> {
            Recipe recipe = invocation.getArgument(0);
            assertEquals(3, recipe.getIngredients().size());
            assertEquals(
                    recipe.getIngredients().get(0).getIngredient().getId(),
                    recipe.getIngredients().get(1).getIngredient().getId());
            return UUID.randomUUID();
        });

        handler.handle(new ImportRecipeFromUrlRequest("https://example.com/recipe"), userId);

        verify(ingredientRepository, times(2)).saveIfAbsent(any());
    }

    @Test
    void handle_ShouldNotStoreIngredients_WhenTheRecipeBreaksARule() throws RecipeExtractionException {
        ExtractedRecipeData invalidData = new ExtractedRecipeData(
                "Ab",
                "A classic Italian pasta dish",
                30L, 15L, 45L,
                (short) 4,
                List.of(new ExtractedIngredient("spaghetti", 400.0, "g", "")),
                List.of("Boil salted water and cook spaghetti until al dente.")
        );
        when(recipeExtractor.extract(any())).thenReturn(invalidData);

        assertThrows(BusinessRuleException.class,
                () -> handler.handle(new ImportRecipeFromUrlRequest("https://example.com/recipe"), userId));

        verify(ingredientRepository, never()).saveIfAbsent(any());
    }
}
