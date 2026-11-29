package com.linkshortener.infra.config;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Properties;

public final class AppConfig {

    public static final Path DEFAULT_PATH = Path.of("config.properties");

    private static final Duration DEFAULT_TTL = Duration.ofHours(24);
    private static final int DEFAULT_MAX_CLICKS = 10;
    private static final int DEFAULT_CODE_LENGTH = 6;
    private static final String DEFAULT_BASE_URL = "clck.ru/";
    private static final Duration DEFAULT_CLEANUP_INTERVAL = Duration.ofSeconds(60);

    private final Duration linkTtl;
    private final int defaultMaxClicks;
    private final int codeLength;
    private final String baseUrl;
    private final Duration cleanupInterval;

    private AppConfig(
            Duration linkTtl,
            int defaultMaxClicks,
            int codeLength,
            String baseUrl,
            Duration cleanupInterval) {
        this.linkTtl = linkTtl;
        this.defaultMaxClicks = defaultMaxClicks;
        this.codeLength = codeLength;
        this.baseUrl = baseUrl;
        this.cleanupInterval = cleanupInterval;
    }

    public static AppConfig load() {
        return load(DEFAULT_PATH);
    }

    public static AppConfig load(Path path) {
        Properties props = new Properties();
        if (Files.exists(path)) {
            try (Reader reader = Files.newBufferedReader(path)) {
                props.load(reader);
            } catch (IOException e) {
                warn(
                        "Не удалось прочитать "
                                + path
                                + ": "
                                + e.getMessage()
                                + ". Используются значения по умолчанию.");
            }
        }
        return from(props);
    }

    static AppConfig from(Properties props) {
        Duration ttl =
                Duration.ofHours(parsePositiveLong(props, "link.ttl.hours", DEFAULT_TTL.toHours()));
        int maxClicks = parsePositiveInt(props, "link.default.max.clicks", DEFAULT_MAX_CLICKS);
        int codeLength = parsePositiveInt(props, "link.code.length", DEFAULT_CODE_LENGTH);
        String baseUrl = props.getProperty("shortener.base.url", DEFAULT_BASE_URL).trim();
        if (baseUrl.isEmpty()) {
            warn(
                    "Параметр shortener.base.url пуст, используется значение по умолчанию: "
                            + DEFAULT_BASE_URL);
            baseUrl = DEFAULT_BASE_URL;
        }
        Duration cleanupInterval =
                Duration.ofSeconds(
                        parsePositiveLong(
                                props,
                                "cleanup.interval.seconds",
                                DEFAULT_CLEANUP_INTERVAL.toSeconds()));
        return new AppConfig(ttl, maxClicks, codeLength, baseUrl, cleanupInterval);
    }

    private static int parsePositiveInt(Properties props, String key, int defaultValue) {
        long value = parsePositiveLong(props, key, defaultValue);
        if (value > Integer.MAX_VALUE) {
            warn(
                    key
                            + " слишком велик ("
                            + value
                            + "), используется значение по умолчанию: "
                            + defaultValue);
            return defaultValue;
        }
        return (int) value;
    }

    private static long parsePositiveLong(Properties props, String key, long defaultValue) {
        String raw = props.getProperty(key);
        if (raw == null || raw.isBlank()) {
            return defaultValue;
        }
        try {
            long value = Long.parseLong(raw.trim());
            if (value <= 0) {
                throw new NumberFormatException("значение должно быть положительным");
            }
            return value;
        } catch (NumberFormatException e) {
            warn(
                    key
                            + " имеет некорректное значение '"
                            + raw.trim()
                            + "', используется значение по умолчанию: "
                            + defaultValue);
            return defaultValue;
        }
    }

    private static void warn(String message) {
        System.err.println("[config] " + message);
    }

    public Duration linkTtl() {
        return linkTtl;
    }

    public int defaultMaxClicks() {
        return defaultMaxClicks;
    }

    public int codeLength() {
        return codeLength;
    }

    public String baseUrl() {
        return baseUrl;
    }

    public Duration cleanupInterval() {
        return cleanupInterval;
    }

    @Override
    public String toString() {
        return "AppConfig{ttl="
                + linkTtl
                + ", defaultMaxClicks="
                + defaultMaxClicks
                + ", codeLength="
                + codeLength
                + ", baseUrl='"
                + baseUrl
                + "'"
                + ", cleanupInterval="
                + cleanupInterval
                + '}';
    }
}
