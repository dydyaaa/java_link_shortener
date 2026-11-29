package com.linkshortener.infra.console;

import com.linkshortener.core.model.Link;
import com.linkshortener.core.notification.NotificationService;
import java.io.PrintStream;

public final class ConsoleNotificationService implements NotificationService {

    private final PrintStream out;

    public ConsoleNotificationService(PrintStream out) {
        this.out = out;
    }

    @Override
    public void notifyClickLimitExhausted(Link link) {
        out.println(
                "[!] Лимит переходов по ссылке "
                        + link.code()
                        + " только что исчерпан ("
                        + link.maxClicks()
                        + ") — ссылка больше недоступна.");
    }

    @Override
    public void notifyClickLimitExceeded(Link link) {
        out.println(
                "[!] Ссылка "
                        + link.code()
                        + " недоступна: лимит переходов ("
                        + link.maxClicks()
                        + ") исчерпан.");
    }

    @Override
    public void notifyLinkExpired(Link link) {
        out.println(
                "[!] Ссылка "
                        + link.code()
                        + " недоступна: срок жизни истёк "
                        + link.expiresAt()
                        + ".");
    }

    @Override
    public void notifyLinkRemovedByTtl(Link link) {
        out.println(
                "[!] Ссылка "
                        + link.code()
                        + " ("
                        + link.originalUrl()
                        + ") автоматически удалена: истекло время жизни.");
    }
}
