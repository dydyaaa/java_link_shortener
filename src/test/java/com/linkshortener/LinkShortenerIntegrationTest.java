package com.linkshortener;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.linkshortener.core.service.CreateLinkResult;
import com.linkshortener.core.service.LinkService;
import com.linkshortener.core.service.exception.ClickLimitExceededException;
import com.linkshortener.core.service.exception.LinkNotFoundException;
import com.linkshortener.core.service.exception.NotLinkOwnerException;
import com.linkshortener.infra.cleanup.LinkCleanupScheduler;
import com.linkshortener.infra.codec.Base62ShortCodeGenerator;
import com.linkshortener.infra.storage.InMemoryLinkRepository;
import com.linkshortener.infra.storage.InMemoryUserRepository;
import com.linkshortener.support.MutableClock;
import com.linkshortener.support.RecordingNotificationService;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LinkShortenerIntegrationTest {

    private static final Instant START = Instant.parse("2026-11-30T00:00:00Z");
    private static final Duration TTL = Duration.ofHours(1);
    private static final String SHARED_URL = "https://www.baeldung.com/java-9-http-client";

    private MutableClock clock;
    private RecordingNotificationService notifications;
    private LinkService service;

    @BeforeEach
    void setUp() {
        clock = new MutableClock(START);
        notifications = new RecordingNotificationService();
        service =
                new LinkService(
                        new InMemoryLinkRepository(),
                        new InMemoryUserRepository(),
                        new Base62ShortCodeGenerator(6),
                        notifications,
                        TTL,
                        10,
                        clock);
    }

    @Test
    void scenarioSameUrlShortenedByDifferentUsersGivesUniqueLinks() {
        CreateLinkResult alice = service.createLink(null, SHARED_URL, null);
        CreateLinkResult bob = service.createLink(null, SHARED_URL, null);

        assertNotEquals(alice.user().id(), bob.user().id());
        assertNotEquals(alice.link().code(), bob.link().code());

        assertEquals(SHARED_URL, service.resolveForRedirect(alice.link().code()));
        assertEquals(SHARED_URL, service.resolveForRedirect(bob.link().code()));
        assertEquals(1, service.getLink(alice.link().code()).clickCount());
        assertEquals(1, service.getLink(bob.link().code()).clickCount());
    }

    @Test
    void scenarioClickLimitExhaustionBlocksLink() {
        CreateLinkResult result = service.createLink(null, SHARED_URL, 2);
        String code = result.link().code();

        service.resolveForRedirect(code);
        service.resolveForRedirect(code);
        assertThrows(ClickLimitExceededException.class, () -> service.resolveForRedirect(code));

        assertTrue(notifications.events().contains("exhausted:" + code));
        assertTrue(notifications.events().contains("exceeded:" + code));
    }

    @Test
    void scenarioExpiredLinkIsRemovedAndUnavailable() {
        CreateLinkResult result = service.createLink(null, SHARED_URL, null);
        String code = result.link().code();

        clock.advance(TTL.plusSeconds(1));

        var removed = service.removeExpiredLinks();
        assertEquals(1, removed.size());
        assertThrows(LinkNotFoundException.class, () -> service.resolveForRedirect(code));
    }

    @Test
    void scenarioOnlyOwnerCanManageLink() {
        CreateLinkResult owner = service.createLink(null, SHARED_URL, 5);
        CreateLinkResult stranger = service.createLink(null, SHARED_URL, 5);
        String code = owner.link().code();

        assertThrows(
                NotLinkOwnerException.class,
                () -> service.updateMaxClicks(stranger.user().id(), code, 100));
        assertThrows(
                NotLinkOwnerException.class, () -> service.deleteLink(stranger.user().id(), code));

        service.updateMaxClicks(owner.user().id(), code, 100);
        assertEquals(100, service.getLink(code).maxClicks());
        service.deleteLink(owner.user().id(), code);
        assertThrows(LinkNotFoundException.class, () -> service.getLink(code));
    }

    @Test
    void scenarioOneUserKeepsManyLinks() {
        CreateLinkResult user = service.createLink(null, "https://a.com", null);
        UUID userId = user.user().id();
        service.createLink(userId, "https://b.com", 3);
        service.createLink(userId, SHARED_URL, 7);

        assertEquals(3, service.listUserLinks(userId).size());
    }

    @Test
    void scenarioCleanupSchedulerRemovesExpiredLinksInBackground() throws Exception {
        LinkService realClockService =
                new LinkService(
                        new InMemoryLinkRepository(),
                        new InMemoryUserRepository(),
                        new Base62ShortCodeGenerator(6),
                        notifications,
                        Duration.ofMillis(150),
                        10,
                        java.time.Clock.systemUTC());
        CreateLinkResult result = realClockService.createLink(null, SHARED_URL, null);
        String code = result.link().code();

        try (LinkCleanupScheduler scheduler =
                new LinkCleanupScheduler(
                        realClockService,
                        Duration.ofMillis(50),
                        notifications::notifyLinkRemovedByTtl)) {
            scheduler.start();
            Thread.sleep(600);
        }

        assertThrows(LinkNotFoundException.class, () -> realClockService.getLink(code));
        assertTrue(notifications.events().contains("removed:" + code));
    }
}
