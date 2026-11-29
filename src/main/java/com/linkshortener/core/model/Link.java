package com.linkshortener.core.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public final class Link {

    private final String code;
    private final String originalUrl;
    private final UUID ownerId;
    private final Instant createdAt;
    private final Instant expiresAt;

    private int maxClicks;
    private int clickCount;

    public Link(
            String code,
            String originalUrl,
            UUID ownerId,
            int maxClicks,
            Instant createdAt,
            Instant expiresAt) {
        this.code = Objects.requireNonNull(code, "code");
        this.originalUrl = Objects.requireNonNull(originalUrl, "originalUrl");
        this.ownerId = Objects.requireNonNull(ownerId, "ownerId");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        this.expiresAt = Objects.requireNonNull(expiresAt, "expiresAt");
        setMaxClicks(maxClicks);
        if (!expiresAt.isAfter(createdAt)) {
            throw new IllegalArgumentException(
                    "Срок жизни ссылки должен быть позже момента создания");
        }
    }

    public String code() {
        return code;
    }

    public String originalUrl() {
        return originalUrl;
    }

    public UUID ownerId() {
        return ownerId;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant expiresAt() {
        return expiresAt;
    }

    public int maxClicks() {
        return maxClicks;
    }

    public int clickCount() {
        return clickCount;
    }

    public void setMaxClicks(int maxClicks) {
        if (maxClicks <= 0) {
            throw new IllegalArgumentException(
                    "Лимит переходов должен быть положительным: " + maxClicks);
        }
        this.maxClicks = maxClicks;
    }

    public boolean isExpired(Instant now) {
        return !now.isBefore(expiresAt);
    }

    public boolean hasClicksLeft() {
        return clickCount < maxClicks;
    }

    public boolean isActive(Instant now) {
        return !isExpired(now) && hasClicksLeft();
    }

    public void registerClick() {
        if (!hasClicksLeft()) {
            throw new IllegalStateException("Лимит переходов по ссылке " + code + " исчерпан");
        }
        clickCount++;
    }

    public boolean isOwnedBy(UUID userId) {
        return ownerId.equals(userId);
    }

    @Override
    public String toString() {
        return "Link{code='"
                + code
                + "', url='"
                + originalUrl
                + "', clicks="
                + clickCount
                + "/"
                + maxClicks
                + ", expiresAt="
                + expiresAt
                + '}';
    }
}
