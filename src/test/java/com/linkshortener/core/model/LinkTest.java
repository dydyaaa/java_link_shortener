package com.linkshortener.core.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LinkTest {

    private static final Instant NOW = Instant.parse("2026-11-30T00:00:00Z");

    private Link linkWithLimit(int maxClicks) {
        return new Link(
                "abc123",
                "https://example.com",
                UUID.randomUUID(),
                maxClicks,
                NOW,
                NOW.plus(Duration.ofHours(24)));
    }

    @Test
    void freshLinkIsActive() {
        assertTrue(linkWithLimit(5).isActive(NOW));
    }

    @Test
    void expiredLinkIsNotActive() {
        Link link = linkWithLimit(5);
        assertFalse(link.isActive(NOW.plus(Duration.ofHours(25))));
        assertTrue(link.isExpired(NOW.plus(Duration.ofHours(25))));
    }

    @Test
    void registerClickIncrementsCounter() {
        Link link = linkWithLimit(2);
        link.registerClick();
        assertEquals(1, link.clickCount());
    }

    @Test
    void registerClickThrowsAfterLimitExhausted() {
        Link link = linkWithLimit(1);
        link.registerClick();
        assertFalse(link.isActive(NOW));
        assertThrows(IllegalStateException.class, link::registerClick);
    }

    @Test
    void setMaxClicksRejectsNonPositiveValues() {
        Link link = linkWithLimit(5);
        assertThrows(IllegalArgumentException.class, () -> link.setMaxClicks(0));
        assertThrows(IllegalArgumentException.class, () -> link.setMaxClicks(-3));
    }

    @Test
    void isOwnedByChecksOwner() {
        UUID owner = UUID.randomUUID();
        Link link =
                new Link(
                        "abc123",
                        "https://example.com",
                        owner,
                        5,
                        NOW,
                        NOW.plus(Duration.ofHours(1)));
        assertTrue(link.isOwnedBy(owner));
        assertFalse(link.isOwnedBy(UUID.randomUUID()));
    }

    @Test
    void constructorRejectsInvalidLifetime() {
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        new Link(
                                "abc123",
                                "https://example.com",
                                UUID.randomUUID(),
                                5,
                                NOW,
                                NOW.minus(Duration.ofHours(1))));
    }
}
