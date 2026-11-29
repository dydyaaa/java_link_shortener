package com.linkshortener.support;

import com.linkshortener.core.model.Link;
import com.linkshortener.core.notification.NotificationService;

import java.util.ArrayList;
import java.util.List;

public final class RecordingNotificationService implements NotificationService {

    private final List<String> events = new ArrayList<>();

    @Override
    public void notifyClickLimitExhausted(Link link) {
        events.add("exhausted:" + link.code());
    }

    @Override
    public void notifyClickLimitExceeded(Link link) {
        events.add("exceeded:" + link.code());
    }

    @Override
    public void notifyLinkExpired(Link link) {
        events.add("expired:" + link.code());
    }

    @Override
    public void notifyLinkRemovedByTtl(Link link) {
        events.add("removed:" + link.code());
    }

    public List<String> events() {
        return events;
    }

    public long count(String prefix) {
        return events.stream().filter(e -> e.startsWith(prefix)).count();
    }
}
