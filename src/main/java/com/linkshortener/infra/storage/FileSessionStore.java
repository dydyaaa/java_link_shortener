package com.linkshortener.infra.storage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.UUID;

public final class FileSessionStore {

    private final Path path;

    public FileSessionStore(Path path) {
        this.path = path;
    }

    public Optional<UUID> load() {
        try {
            if (!Files.exists(path)) {
                return Optional.empty();
            }
            String raw = Files.readString(path).trim();
            if (raw.isEmpty()) {
                return Optional.empty();
            }
            return Optional.of(UUID.fromString(raw));
        } catch (IOException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    public void save(UUID userId) {
        try {
            if (path.getParent() != null) {
                Files.createDirectories(path.getParent());
            }
            Files.writeString(path, userId.toString());
        } catch (IOException e) {
            System.err.println("[session] Не удалось сохранить сессию: " + e.getMessage());
        }
    }
}
