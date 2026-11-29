package com.linkshortener.core.service.exception;

public abstract class LinkServiceException extends RuntimeException {

    protected LinkServiceException(String message) {
        super(message);
    }
}
