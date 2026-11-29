package com.linkshortener.core.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public final class User {

    private final UUID id;
    private final Instant createdAt;

    public User(UUID id, Instant createdAt) {
        this.id = Objects.requireNonNull(id, "id");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
    }

    public static User create(Instant now) {
        return new User(UUID.randomUUID(), now);
    }

    public UUID id() {
        return id;
    }

    public Instant createdAt() {
        return createdAt;
    }

    @Override
    public String toString() {
        return "User{id=" + id + '}';
    }
}
