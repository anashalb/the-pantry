package com.thepantry.recipeservice;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class RecipeServiceApplicationTests {

    // Loads the full context without binding a port, so it passes while the app is running locally
    @Test
    void contextLoads() {
    }

}
