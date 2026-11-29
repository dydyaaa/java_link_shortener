package com.linkshortener.infra.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AppConfigTest {

    @TempDir Path tempDir;

    @Test
    void usesDefaultsWhenFileMissing() {
        AppConfig config = AppConfig.load(tempDir.resolve("missing.properties"));
        assertEquals(Duration.ofHours(24), config.linkTtl());
        assertEquals(10, config.defaultMaxClicks());
        assertEquals(6, config.codeLength());
        assertEquals("clck.ru/", config.baseUrl());
        assertEquals(Duration.ofSeconds(60), config.cleanupInterval());
    }

    @Test
    void readsValuesFromFile() throws Exception {
        Path file = tempDir.resolve("config.properties");
        Files.writeString(
                file,
                """
                link.ttl.hours=1
                link.default.max.clicks=5
                link.code.length=8
                shortener.base.url=sho.rt/
                cleanup.interval.seconds=10
                """);
        AppConfig config = AppConfig.load(file);
        assertEquals(Duration.ofHours(1), config.linkTtl());
        assertEquals(5, config.defaultMaxClicks());
        assertEquals(8, config.codeLength());
        assertEquals("sho.rt/", config.baseUrl());
        assertEquals(Duration.ofSeconds(10), config.cleanupInterval());
    }

    @Test
    void fallsBackToDefaultsOnInvalidValues() throws Exception {
        Path file = tempDir.resolve("config.properties");
        Files.writeString(
                file,
                """
                link.ttl.hours=abc
                link.default.max.clicks=-5
                link.code.length=0
                cleanup.interval.seconds=
                """);
        AppConfig config = AppConfig.load(file);
        assertEquals(Duration.ofHours(24), config.linkTtl());
        assertEquals(10, config.defaultMaxClicks());
        assertEquals(6, config.codeLength());
        assertEquals(Duration.ofSeconds(60), config.cleanupInterval());
    }
}
