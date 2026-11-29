package com.linkshortener.core.validation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class UrlValidatorTest {

    @Test
    void acceptsHttpUrl() {
        assertEquals("http://example.com/page", UrlValidator.normalize("http://example.com/page"));
    }

    @Test
    void acceptsHttpsUrl() {
        assertEquals("https://example.com", UrlValidator.normalize("https://example.com"));
    }

    @Test
    void addsHttpsWhenSchemeMissing() {
        assertEquals("https://example.com", UrlValidator.normalize("example.com"));
    }

    @Test
    void rejectsNullAndBlank() {
        assertThrows(IllegalArgumentException.class, () -> UrlValidator.normalize(null));
        assertThrows(IllegalArgumentException.class, () -> UrlValidator.normalize("   "));
    }

    @Test
    void rejectsNonHttpSchemes() {
        assertThrows(
                IllegalArgumentException.class, () -> UrlValidator.normalize("ftp://example.com"));
    }

    @Test
    void rejectsUrlWithoutHost() {
        assertThrows(IllegalArgumentException.class, () -> UrlValidator.normalize("https://"));
    }

    @Test
    void rejectsMalformedUrl() {
        assertThrows(
                IllegalArgumentException.class,
                () -> UrlValidator.normalize("https://exa mple.com"));
    }
}
