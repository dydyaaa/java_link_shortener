package com.linkshortener.core.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.linkshortener.core.model.Link;
import com.linkshortener.core.service.exception.ClickLimitExceededException;
import com.linkshortener.core.service.exception.LinkExpiredException;
import com.linkshortener.core.service.exception.LinkNotFoundException;
import com.linkshortener.core.service.exception.NotLinkOwnerException;
import com.linkshortener.infra.codec.Base62ShortCodeGenerator;
import com.linkshortener.infra.storage.InMemoryLinkRepository;
import com.linkshortener.infra.storage.InMemoryUserRepository;
import com.linkshortener.support.MutableClock;
import com.linkshortener.support.RecordingNotificationService;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LinkServiceTest {

    private static final Instant START = Instant.parse("2026-11-30T00:00:00Z");
    private static final Duration TTL = Duration.ofHours(24);

    private MutableClock clock;
    private RecordingNotificationService notifications;
    private LinkService service;

    @BeforeEach
    void setUp() {
        clock = new MutableClock(START);
        notifications = new RecordingNotificationService();
        service = newService(new Base62ShortCodeGenerator(6));
    }

    private LinkService newService(ShortCodeGenerator generator) {
        return new LinkService(
                new InMemoryLinkRepository(),
                new InMemoryUserRepository(),
                generator,
                notifications,
                TTL,
                10,
                clock);
    }

    @Test
    void createsUuidOnFirstRequest() {
        CreateLinkResult result = service.createLink(null, "https://example.com", null);
        assertTrue(result.newUser());
        assertNotEquals(null, result.user().id());
    }

    @Test
    void reusesExistingUserUuid() {
        CreateLinkResult first = service.createLink(null, "https://example.com", null);
        CreateLinkResult second = service.createLink(first.user().id(), "https://other.com", null);
        assertFalse(second.newUser());
        assertEquals(first.user().id(), second.user().id());
        assertEquals(2, service.listUserLinks(first.user().id()).size());
    }

    @Test
    void differentUsersGetUniqueCodesForSameUrl() {
        CreateLinkResult first = service.createLink(null, "https://example.com", null);
        CreateLinkResult second = service.createLink(null, "https://example.com", null);
        assertNotEquals(first.link().code(), second.link().code());
    }

    @Test
    void appliesDefaultLimitFromConfig() {
        CreateLinkResult result = service.createLink(null, "https://example.com", null);
        assertEquals(10, result.link().maxClicks());
    }

    @Test
    void retriesGenerationOnCollision() {
        AtomicInteger calls = new AtomicInteger();
        ShortCodeGenerator colliding = (ownerId, url, attempt) -> "C" + attempt;
        LinkService collidingService = newService(colliding);
        UUID user = UUID.randomUUID();
        collidingService.createLink(user, "https://a.com", null);
        CreateLinkResult second = collidingService.createLink(user, "https://a.com", null);
        assertEquals("C1", second.link().code());
    }

    @Test
    void resolveCountsClicksAndReturnsUrl() {
        CreateLinkResult result = service.createLink(null, "https://example.com", 3);
        String code = result.link().code();
        assertEquals("https://example.com", service.resolveForRedirect(code));
        assertEquals("https://example.com", service.resolveForRedirect(code));
        assertEquals(2, service.getLink(code).clickCount());
    }

    @Test
    void blocksRedirectAfterLimitAndNotifies() {
        CreateLinkResult result = service.createLink(null, "https://example.com", 1);
        String code = result.link().code();
        service.resolveForRedirect(code);
        assertEquals(1, notifications.count("exhausted:"));
        assertThrows(ClickLimitExceededException.class, () -> service.resolveForRedirect(code));
        assertEquals(1, notifications.count("exceeded:"));
    }

    @Test
    void blocksRedirectAfterTtlAndNotifies() {
        CreateLinkResult result = service.createLink(null, "https://example.com", 5);
        String code = result.link().code();
        clock.advance(TTL.plusMinutes(1));
        assertThrows(LinkExpiredException.class, () -> service.resolveForRedirect(code));
        assertEquals(1, notifications.count("expired:"));
    }

    @Test
    void removeExpiredLinksDeletesOnlyExpired() {
        CreateLinkResult stale = service.createLink(null, "https://stale.com", null);
        clock.advance(Duration.ofHours(1));
        CreateLinkResult fresh = service.createLink(null, "https://fresh.com", null);
        clock.advance(TTL.minusMinutes(30));
        var removed = service.removeExpiredLinks();
        assertEquals(1, removed.size());
        assertEquals(stale.link().code(), removed.get(0).code());
        assertThrows(LinkNotFoundException.class, () -> service.getLink(stale.link().code()));
        assertEquals("https://fresh.com", service.resolveForRedirect(fresh.link().code()));
    }

    @Test
    void updateMaxClicksWorksForOwner() {
        CreateLinkResult result = service.createLink(null, "https://example.com", 5);
        Link updated = service.updateMaxClicks(result.user().id(), result.link().code(), 20);
        assertEquals(20, updated.maxClicks());
    }

    @Test
    void updateMaxClicksForbiddenForStranger() {
        CreateLinkResult result = service.createLink(null, "https://example.com", 5);
        UUID stranger = UUID.randomUUID();
        assertThrows(
                NotLinkOwnerException.class,
                () -> service.updateMaxClicks(stranger, result.link().code(), 20));
    }

    @Test
    void deleteLinkForbiddenForStranger() {
        CreateLinkResult result = service.createLink(null, "https://example.com", 5);
        UUID stranger = UUID.randomUUID();
        assertThrows(
                NotLinkOwnerException.class,
                () -> service.deleteLink(stranger, result.link().code()));
    }

    @Test
    void deleteLinkWorksForOwner() {
        CreateLinkResult result = service.createLink(null, "https://example.com", 5);
        service.deleteLink(result.user().id(), result.link().code());
        assertThrows(LinkNotFoundException.class, () -> service.getLink(result.link().code()));
    }

    @Test
    void throwsNotFoundForUnknownCode() {
        assertThrows(LinkNotFoundException.class, () -> service.resolveForRedirect("nope"));
    }

    @Test
    void rejectsInvalidUrlAndLimit() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.createLink(null, "ftp://example.com", null));
        assertThrows(
                IllegalArgumentException.class,
                () -> service.createLink(null, "https://example.com", 0));
    }
}
