package com.linkshortener.infra.storage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileSessionStoreTest {

    @TempDir
    Path tempDir;

    @Test
    void returnsEmptyWhenFileMissing() {
        FileSessionStore store = new FileSessionStore(tempDir.resolve("session.txt"));
        assertTrue(store.load().isEmpty());
    }

    @Test
    void savesAndLoadsUuid() {
        FileSessionStore store = new FileSessionStore(tempDir.resolve("nested/session.txt"));
        UUID id = UUID.randomUUID();
        store.save(id);
        assertEquals(id, store.load().orElseThrow());
    }

    @Test
    void returnsEmptyOnCorruptedFile() throws Exception {
        Path file = tempDir.resolve("session.txt");
        Files.writeString(file, "not-a-uuid");
        FileSessionStore store = new FileSessionStore(file);
        assertTrue(store.load().isEmpty());
    }
}
