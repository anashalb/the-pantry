package com.thepantry.recipeservice.infrastructure.extraction;

public interface ILlmClient {
    String complete(String systemPrompt, String userMessage);
}
