package com.thepantry.recipeservice.infrastructure.extraction;

import com.openai.client.OpenAIClient;
import com.openai.client.okhttp.OpenAIOkHttpClient;
import com.openai.models.ChatModel;
import com.openai.models.chat.completions.ChatCompletionCreateParams;
import com.thepantry.recipeservice.application.recipes.importRecipeFromUrl.RecipeExtractionException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "llm.provider", havingValue = "openai")
public class OpenAiLlmClient implements ILlmClient {

    private final OpenAIClient openAiClient;

    public OpenAiLlmClient(@Value("${openai.api-key}") String apiKey) {
        this.openAiClient = OpenAIOkHttpClient.builder()
                .apiKey(apiKey)
                .build();
    }

    @Override
    public String complete(String systemPrompt, String userMessage) {
        try {
            ChatCompletionCreateParams params = ChatCompletionCreateParams.builder()
                    .model(ChatModel.GPT_4_1)
                    .addSystemMessage(systemPrompt)
                    .addUserMessage(userMessage)
                    .build();

            return openAiClient.chat().completions().create(params)
                    .choices().get(0)
                    .message().content()
                    .orElseThrow(() -> new RecipeExtractionException("OpenAI returned no text content"));
        } catch (RecipeExtractionException e) {
            throw e;
        } catch (Exception e) {
            throw new RecipeExtractionException("OpenAI LLM call failed: " + e.getMessage(), e);
        }
    }
}
