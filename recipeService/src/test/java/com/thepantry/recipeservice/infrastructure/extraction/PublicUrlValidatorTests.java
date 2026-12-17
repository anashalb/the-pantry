package com.thepantry.recipeservice.infrastructure.extraction;

import com.thepantry.recipeservice.application.recipes.importRecipeFromUrl.InvalidRecipeUrlException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.net.URI;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

// IP literals are used throughout so the tests never depend on DNS
class PublicUrlValidatorTests {

    @ParameterizedTest
    @ValueSource(strings = {
            "https://93.184.216.34/recipes/cake",
            "http://93.184.216.34:8080/recipes/cake?id=1",
            "https://[2606:2800:220:1:248:1893:25c8:1946]/recipe",
    })
    void validate_ShouldAcceptPublicHttpUrls(String url) {
        assertEquals(URI.create(url), PublicUrlValidator.validate(url));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {
            "",
            "   ",
            "not a url",
            "/relative/path",
            "file:///etc/passwd",
            "ftp://93.184.216.34/recipe",
            "jar:http://93.184.216.34/a.jar!/",
            "http:///no-host",
    })
    void validate_ShouldRejectMalformedOrNonHttpUrls(String url) {
        assertThrows(InvalidRecipeUrlException.class, () -> PublicUrlValidator.validate(url));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "http://127.0.0.1/",
            "http://127.0.0.1:8080/actuator",
            "http://localhost:5432/",
            "http://0.0.0.0/",
            "http://10.0.0.5/",
            "http://172.16.0.1/",
            "http://192.168.1.1/",
            "http://169.254.169.254/latest/meta-data/",
            "http://100.64.0.1/",
            "http://224.0.0.1/",
            "http://[::1]/",
            "http://[fe80::1]/",
            "http://[fd00::1]/",
            "http://[::ffff:127.0.0.1]/",
    })
    void validate_ShouldRejectUrlsPointingAtInternalAddresses(String url) {
        assertThrows(InvalidRecipeUrlException.class, () -> PublicUrlValidator.validate(url));
    }

    @Test
    void validate_ShouldRejectRedirectTargetsPointingAtInternalAddresses() {
        URI redirected = URI.create("https://93.184.216.34/recipe").resolve("http://169.254.169.254/");
        assertThrows(InvalidRecipeUrlException.class, () -> PublicUrlValidator.validate(redirected));
    }
}
