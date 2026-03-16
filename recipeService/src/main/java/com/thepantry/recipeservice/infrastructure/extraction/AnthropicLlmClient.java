package com.thepantry.recipeservice.infrastructure.extraction;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.Model;
import com.thepantry.recipeservice.application.recipes.importRecipeFromUrl.RecipeExtractionException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "llm.provider", havingValue = "anthropic", matchIfMissing = true)
public class AnthropicLlmClient implements ILlmClient {

    private final AnthropicClient anthropicClient;

    public AnthropicLlmClient(@Value("${anthropic.api-key}") String apiKey) {
        this.anthropicClient = AnthropicOkHttpClient.builder()
                .apiKey(apiKey)
                .build();
    }

    @Override
    public String complete(String systemPrompt, String userMessage) {
        try {
            var params = MessageCreateParams.builder()
                    .model(Model.CLAUDE_HAIKU_4_5_20251001)
                    .maxTokens(4096)
                    .system(systemPrompt)
                    .addUserMessage(userMessage)
                    .build();

            var response = anthropicClient.messages().create(params);

            return response.content().stream()
                    .filter(b -> b.isText())
                    .map(b -> b.asText().text())
                    .findFirst()
                    .orElseThrow(() -> new RecipeExtractionException("LLM returned no text content"));
        } catch (RecipeExtractionException e) {
            throw e;
        } catch (Exception e) {
            throw new RecipeExtractionException("Anthropic LLM call failed: " + e.getMessage(), e);
        }
    }
}
