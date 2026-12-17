package com.thepantry.recipeservice.infrastructure.extraction;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.thepantry.recipeservice.application.recipes.importRecipeFromUrl.ExtractedRecipeData;
import com.thepantry.recipeservice.application.recipes.importRecipeFromUrl.IRecipeExtractor;
import com.thepantry.recipeservice.application.recipes.importRecipeFromUrl.InvalidRecipeUrlException;
import com.thepantry.recipeservice.application.recipes.importRecipeFromUrl.RecipeExtractionException;
import com.thepantry.recipeservice.domains.IUnitConfiguration;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Component
public class RecipeExtractorImpl implements IRecipeExtractor {

    private static final Pattern LD_JSON_PATTERN = Pattern.compile(
            "<script[^>]*type=[\"']application/ld\\+json[\"'][^>]*>(.*?)</script>",
            Pattern.DOTALL | Pattern.CASE_INSENSITIVE);

    private static final int MAX_REDIRECTS = 5;

    private final ILlmClient llmClient;
    private final ObjectMapper objectMapper;
    private final IUnitConfiguration unitConfiguration;

    public RecipeExtractorImpl(
            ILlmClient llmClient,
            ObjectMapper objectMapper,
            IUnitConfiguration unitConfiguration) {
        this.llmClient = llmClient;
        this.objectMapper = objectMapper;
        this.unitConfiguration = unitConfiguration;
    }

    @Override
    public ExtractedRecipeData extract(String url) throws RecipeExtractionException {
        String html = fetchUrl(url);
        String llmInput = buildLlmInput(html);
        String systemPrompt = buildSystemPrompt();
        String responseText = llmClient.complete(systemPrompt, llmInput);
        return parseResponse(responseText);
    }

    private String fetchUrl(String url) throws RecipeExtractionException {
        // Redirects are followed by hand so every hop is checked, not just the first URL
        URI uri = PublicUrlValidator.validate(url);

        try {
            HttpClient client = HttpClient.newBuilder()
                    .followRedirects(HttpClient.Redirect.NEVER)
                    .connectTimeout(Duration.ofSeconds(10))
                    .build();

            for (int hop = 0; hop <= MAX_REDIRECTS; hop++) {
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(uri)
                        .timeout(Duration.ofSeconds(15))
                        .header("User-Agent", "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36")
                        .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                        .header("Accept-Language", "en-US,en;q=0.5")
                        .GET()
                        .build();

                HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
                int status = response.statusCode();

                if (status >= 300 && status < 400) {
                    String location = response.headers().firstValue("Location")
                            .orElseThrow(() -> new RecipeExtractionException(
                                    "Failed to fetch URL: redirect without a location"));
                    uri = PublicUrlValidator.validate(uri.resolve(location));
                    continue;
                }

                if (status < 200 || status >= 300) {
                    throw new RecipeExtractionException("Failed to fetch URL: received HTTP " + status);
                }

                return response.body();
            }

            throw new RecipeExtractionException("Failed to fetch URL: too many redirects");
        } catch (RecipeExtractionException | InvalidRecipeUrlException e) {
            throw e;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RecipeExtractionException("Failed to fetch URL: interrupted", e);
        } catch (Exception e) {
            throw new RecipeExtractionException("Failed to fetch URL: " + e.getMessage(), e);
        }
    }

    private String buildLlmInput(String html) {
        String schemaOrgText = extractSchemaOrgRecipe(html);
        if (schemaOrgText != null) {
            return "Schema.org Recipe data:\n" + schemaOrgText;
        }
        int maxLength = 30_000;
        return "HTML content:\n" + (html.length() > maxLength ? html.substring(0, maxLength) : html);
    }

    private String extractSchemaOrgRecipe(String html) {
        Matcher matcher = LD_JSON_PATTERN.matcher(html);
        List<String> blocks = new ArrayList<>();

        while (matcher.find()) {
            blocks.add(matcher.group(1).trim());
        }

        for (String block : blocks) {
            try {
                JsonNode node = objectMapper.readTree(block);
                JsonNode recipeNode = findRecipeNode(node);
                if (recipeNode != null) {
                    return buildCompactSchemaOrgText(recipeNode);
                }
            } catch (Exception ignored) {
                // skip unparseable blocks
            }
        }
        return null;
    }

    private JsonNode findRecipeNode(JsonNode node) {
        if (node.isArray()) {
            for (JsonNode item : node) {
                JsonNode found = findRecipeNode(item);
                if (found != null) return found;
            }
        } else if (node.isObject()) {
            JsonNode typeNode = node.get("@type");
            if (typeNode != null) {
                String type = typeNode.isArray()
                        ? typeNode.toString()
                        : typeNode.asText();
                if (type.contains("Recipe")) return node;
            }
        }
        return null;
    }

    private String buildCompactSchemaOrgText(JsonNode recipe) {
        StringBuilder sb = new StringBuilder();
        appendIfPresent(sb, "Name", recipe, "name");
        appendIfPresent(sb, "Description", recipe, "description");
        appendIfPresent(sb, "CookTime", recipe, "cookTime");
        appendIfPresent(sb, "PrepTime", recipe, "prepTime");
        appendIfPresent(sb, "TotalTime", recipe, "totalTime");
        appendIfPresent(sb, "RecipeYield", recipe, "recipeYield");

        JsonNode ingredients = recipe.get("recipeIngredient");
        if (ingredients != null && ingredients.isArray()) {
            sb.append("Ingredients:\n");
            for (JsonNode ing : ingredients) {
                sb.append("  - ").append(ing.asText()).append("\n");
            }
        }

        JsonNode instructions = recipe.get("recipeInstructions");
        if (instructions != null) {
            sb.append("Instructions:\n");
            if (instructions.isArray()) {
                for (JsonNode step : instructions) {
                    String text = step.isObject()
                            ? step.path("text").asText(step.asText())
                            : step.asText();
                    sb.append("  - ").append(text).append("\n");
                }
            } else {
                sb.append("  ").append(instructions.asText()).append("\n");
            }
        }

        return sb.toString();
    }

    private void appendIfPresent(StringBuilder sb, String label, JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value != null && !value.isNull()) {
            sb.append(label).append(": ").append(value.asText()).append("\n");
        }
    }

    private String buildSystemPrompt() {
        return """
                You are a recipe extraction assistant. Extract recipe information from the provided content and return ONLY a JSON object with no additional text, explanations, or markdown formatting.

                Output the JSON with these exact snake_case keys:
                {
                  "name": "string (recipe name)",
                  "description": "string (brief description)",
                  "cooking_time_minutes": number (integer, minutes spent actively cooking),
                  "preparation_time_minutes": number (integer, minutes spent preparing),
                  "ready_in_time_minutes": number (integer, total time including cooking and prep),
                  "servings": number (integer, number of servings),
                  "ingredients": [
                    {
                      "name": "string (ingredient name only, no quantities)",
                      "quantity": number (decimal, greater than 0),
                      "measurement_unit": "string (unit from the valid list)",
                      "preparation_method": "string (e.g. diced, chopped, or empty string)"
                    }
                  ],
                  "steps": ["string (step 1)", "string (step 2)", ...]
                }

                Valid measurement units (use ONLY these exact strings):
                Volume: %s
                Weight: %s
                Count: %s

                Rules:
                - Use only units from the valid list above. Keep the unit the recipe uses when it is in the list.
                - For ingredients that are counted rather than measured (e.g. 2 eggs, 1 onion), use a count unit such as "piece".
                - For ingredients with no stated amount (e.g. salt to taste), use quantity 1 and the unit "pinch".
                - All time values must be at least 1 (use 1 if unknown).
                - Servings must be at least 1.
                - Each step must be at least 3 characters.
                - Return only raw JSON, no markdown code blocks.
                """.formatted(
                unitsOfType(IUnitConfiguration.UnitType.VOLUME),
                unitsOfType(IUnitConfiguration.UnitType.WEIGHT),
                unitsOfType(IUnitConfiguration.UnitType.COUNT));
    }

    private String unitsOfType(IUnitConfiguration.UnitType type) {
        return unitConfiguration.getAllUnits().stream()
                .filter(unit -> unit.type() == type)
                .map(IUnitConfiguration.UnitInfo::shortName)
                .collect(Collectors.joining(", "));
    }

    private ExtractedRecipeData parseResponse(String responseText) throws RecipeExtractionException {
        try {
            String json = responseText.strip();
            // Strip markdown code fences if the model wraps the JSON anyway
            if (json.startsWith("```")) {
                json = json.replaceFirst("^```[a-zA-Z]*\\n?", "").replaceFirst("```$", "").strip();
            }
            return objectMapper.readValue(json, ExtractedRecipeData.class);
        } catch (Exception e) {
            throw new RecipeExtractionException("Failed to parse LLM response as recipe JSON: " + e.getMessage(), e);
        }
    }
}
