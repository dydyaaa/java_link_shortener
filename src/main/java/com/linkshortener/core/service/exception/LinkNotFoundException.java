package com.linkshortener.core.service.exception;

public final class LinkNotFoundException extends LinkServiceException {

    public LinkNotFoundException(String code) {
        super("Ссылка не найдена: " + code);
    }
}
