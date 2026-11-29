package com.linkshortener.core.service;

import com.linkshortener.core.model.Link;
import com.linkshortener.core.model.User;
import com.linkshortener.core.notification.NotificationService;
import com.linkshortener.core.repository.LinkRepository;
import com.linkshortener.core.repository.UserRepository;
import com.linkshortener.core.service.exception.ClickLimitExceededException;
import com.linkshortener.core.service.exception.LinkExpiredException;
import com.linkshortener.core.service.exception.LinkNotFoundException;
import com.linkshortener.core.service.exception.NotLinkOwnerException;
import com.linkshortener.core.validation.UrlValidator;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class LinkService {

    private static final int MAX_GENERATION_ATTEMPTS = 100;

    private final LinkRepository linkRepository;
    private final UserRepository userRepository;
    private final ShortCodeGenerator codeGenerator;
    private final NotificationService notificationService;
    private final Duration linkTtl;
    private final int defaultMaxClicks;
    private final Clock clock;

    public LinkService(
            LinkRepository linkRepository,
            UserRepository userRepository,
            ShortCodeGenerator codeGenerator,
            NotificationService notificationService,
            Duration linkTtl,
            int defaultMaxClicks,
            Clock clock) {
        this.linkRepository = Objects.requireNonNull(linkRepository);
        this.userRepository = Objects.requireNonNull(userRepository);
        this.codeGenerator = Objects.requireNonNull(codeGenerator);
        this.notificationService = Objects.requireNonNull(notificationService);
        this.linkTtl = Objects.requireNonNull(linkTtl);
        this.defaultMaxClicks = defaultMaxClicks;
        this.clock = Objects.requireNonNull(clock);
    }

    public CreateLinkResult createLink(UUID userId, String originalUrl, Integer maxClicks) {
        String normalizedUrl = UrlValidator.normalize(originalUrl);
        if (maxClicks != null && maxClicks <= 0) {
            throw new IllegalArgumentException(
                    "Лимит переходов должен быть положительным: " + maxClicks);
        }
        User user = resolveUser(userId);
        int limit = maxClicks != null ? maxClicks : defaultMaxClicks;
        String code = generateUniqueCode(user.id(), normalizedUrl);
        Instant now = clock.instant();
        Link link = new Link(code, normalizedUrl, user.id(), limit, now, now.plus(linkTtl));
        linkRepository.save(link);
        return new CreateLinkResult(user, link, userId == null);
    }

    public String resolveForRedirect(String code) {
        Link link = getLink(code);
        synchronized (link) {
            Instant now = clock.instant();
            if (link.isExpired(now)) {
                notificationService.notifyLinkExpired(link);
                throw new LinkExpiredException(code);
            }
            if (!link.hasClicksLeft()) {
                notificationService.notifyClickLimitExceeded(link);
                throw new ClickLimitExceededException(code);
            }
            link.registerClick();
            if (!link.hasClicksLeft()) {
                notificationService.notifyClickLimitExhausted(link);
            }
            return link.originalUrl();
        }
    }

    public List<Link> listUserLinks(UUID userId) {
        return linkRepository.findByOwnerId(userId);
    }

    public Link updateMaxClicks(UUID userId, String code, int newMaxClicks) {
        Link link = getOwnedLink(userId, code);
        link.setMaxClicks(newMaxClicks);
        return link;
    }

    public void deleteLink(UUID userId, String code) {
        Link link = getOwnedLink(userId, code);
        linkRepository.deleteByCode(link.code());
    }

    public Link getLink(String code) {
        return linkRepository.findByCode(code).orElseThrow(() -> new LinkNotFoundException(code));
    }

    public List<Link> removeExpiredLinks() {
        Instant now = clock.instant();
        List<Link> expired =
                linkRepository.findAll().stream().filter(link -> link.isExpired(now)).toList();
        expired.forEach(link -> linkRepository.deleteByCode(link.code()));
        return expired;
    }

    private User resolveUser(UUID userId) {
        if (userId != null) {
            return userRepository
                    .findById(userId)
                    .orElseGet(
                            () -> {
                                User user = new User(userId, clock.instant());
                                userRepository.save(user);
                                return user;
                            });
        }
        User user = User.create(clock.instant());
        userRepository.save(user);
        return user;
    }

    private Link getOwnedLink(UUID userId, String code) {
        Link link = getLink(code);
        if (!link.isOwnedBy(userId)) {
            throw new NotLinkOwnerException(code);
        }
        return link;
    }

    private String generateUniqueCode(UUID ownerId, String originalUrl) {
        for (int attempt = 0; attempt < MAX_GENERATION_ATTEMPTS; attempt++) {
            String code = codeGenerator.generate(ownerId, originalUrl, attempt);
            if (linkRepository.findByCode(code).isEmpty()) {
                return code;
            }
        }
        throw new IllegalStateException(
                "Не удалось сгенерировать уникальный код за "
                        + MAX_GENERATION_ATTEMPTS
                        + " попыток");
    }
}
