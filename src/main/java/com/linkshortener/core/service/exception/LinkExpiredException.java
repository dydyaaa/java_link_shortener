package com.linkshortener.core.service.exception;

public final class LinkExpiredException extends LinkServiceException {

    public LinkExpiredException(String code) {
        super("Срок жизни ссылки истёк: " + code);
    }
}
