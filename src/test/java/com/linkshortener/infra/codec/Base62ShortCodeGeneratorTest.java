package com.linkshortener.infra.codec;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Base62ShortCodeGeneratorTest {

    private final Base62ShortCodeGenerator generator = new Base62ShortCodeGenerator(6);

    @Test
    void generatesCodeOfConfiguredLength() {
        String code = generator.generate(UUID.randomUUID(), "https://example.com", 0);
        assertEquals(6, code.length());
    }

    @Test
    void generatesOnlyBase62Characters() {
        String code = generator.generate(UUID.randomUUID(), "https://example.com", 0);
        assertTrue(code.matches("[0-9a-zA-Z]+"));
    }

    @Test
    void isDeterministicForSameInput() {
        UUID user = UUID.randomUUID();
        String first = generator.generate(user, "https://example.com", 0);
        String second = generator.generate(user, "https://example.com", 0);
        assertEquals(first, second);
    }

    @Test
    void differentUsersGetDifferentCodesForSameUrl() {
        String url = "https://www.baeldung.com/java-9-http-client";
        String first = generator.generate(UUID.randomUUID(), url, 0);
        String second = generator.generate(UUID.randomUUID(), url, 0);
        assertNotEquals(first, second);
    }

    @Test
    void differentAttemptsGiveDifferentCodes() {
        UUID user = UUID.randomUUID();
        String first = generator.generate(user, "https://example.com", 0);
        String second = generator.generate(user, "https://example.com", 1);
        assertNotEquals(first, second);
    }

    @Test
    void rejectsNonPositiveCodeLength() {
        assertThrows(IllegalArgumentException.class, () -> new Base62ShortCodeGenerator(0));
        assertThrows(IllegalArgumentException.class, () -> new Base62ShortCodeGenerator(-1));
    }
}
