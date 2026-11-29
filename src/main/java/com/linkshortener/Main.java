package com.linkshortener;

import com.linkshortener.cli.LinkShortenerCli;
import com.linkshortener.core.service.LinkService;
import com.linkshortener.infra.cleanup.LinkCleanupScheduler;
import com.linkshortener.infra.codec.Base62ShortCodeGenerator;
import com.linkshortener.infra.config.AppConfig;
import com.linkshortener.infra.console.ConsoleNotificationService;
import com.linkshortener.infra.storage.FileSessionStore;
import com.linkshortener.infra.storage.InMemoryLinkRepository;
import com.linkshortener.infra.storage.InMemoryUserRepository;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Clock;

public class Main {

    public static void main(String[] args) {
        System.setOut(
                new PrintStream(
                        new FileOutputStream(FileDescriptor.out), true, StandardCharsets.UTF_8));
        System.setErr(
                new PrintStream(
                        new FileOutputStream(FileDescriptor.err), true, StandardCharsets.UTF_8));

        AppConfig config = AppConfig.load();
        ConsoleNotificationService notifications = new ConsoleNotificationService(System.out);
        LinkService linkService =
                new LinkService(
                        new InMemoryLinkRepository(),
                        new InMemoryUserRepository(),
                        new Base62ShortCodeGenerator(config.codeLength()),
                        notifications,
                        config.linkTtl(),
                        config.defaultMaxClicks(),
                        Clock.systemUTC());

        try (LinkCleanupScheduler scheduler =
                new LinkCleanupScheduler(
                        linkService,
                        config.cleanupInterval(),
                        notifications::notifyLinkRemovedByTtl)) {
            scheduler.start();
            new LinkShortenerCli(
                            linkService,
                            config.baseUrl(),
                            new FileSessionStore(Path.of("data", "session.txt")),
                            System.in,
                            System.out,
                            Clock.systemUTC())
                    .run();
        }
    }
}
