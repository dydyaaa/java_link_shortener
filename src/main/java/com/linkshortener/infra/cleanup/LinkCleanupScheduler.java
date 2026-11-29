package com.linkshortener.infra.cleanup;

import com.linkshortener.core.model.Link;
import com.linkshortener.core.service.LinkService;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

public final class LinkCleanupScheduler implements AutoCloseable {

    private final LinkService linkService;
    private final Duration interval;
    private final Consumer<Link> onLinkRemoved;
    private final ScheduledExecutorService executor;

    public LinkCleanupScheduler(
            LinkService linkService, Duration interval, Consumer<Link> onLinkRemoved) {
        this.linkService = Objects.requireNonNull(linkService);
        this.interval = Objects.requireNonNull(interval);
        this.onLinkRemoved = Objects.requireNonNull(onLinkRemoved);
        this.executor =
                Executors.newSingleThreadScheduledExecutor(
                        runnable -> {
                            Thread thread = new Thread(runnable, "link-cleanup");
                            thread.setDaemon(true);
                            return thread;
                        });
    }

    public void start() {
        executor.scheduleWithFixedDelay(
                this::cleanupSafely,
                interval.toMillis(),
                interval.toMillis(),
                TimeUnit.MILLISECONDS);
    }

    private void cleanupSafely() {
        try {
            List<Link> removed = linkService.removeExpiredLinks();
            removed.forEach(onLinkRemoved);
        } catch (RuntimeException e) {
            System.err.println("[cleanup] Ошибка при очистке ссылок: " + e.getMessage());
        }
    }

    @Override
    public void close() {
        executor.shutdownNow();
    }
}
