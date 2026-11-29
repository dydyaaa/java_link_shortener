package com.linkshortener.core.notification;

import com.linkshortener.core.model.Link;

public interface NotificationService {

    void notifyClickLimitExhausted(Link link);

    void notifyClickLimitExceeded(Link link);

    void notifyLinkExpired(Link link);

    void notifyLinkRemovedByTtl(Link link);
}
