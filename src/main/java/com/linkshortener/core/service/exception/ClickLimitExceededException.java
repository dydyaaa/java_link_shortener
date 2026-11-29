package com.linkshortener.core.service.exception;

public final class ClickLimitExceededException extends LinkServiceException {

    public ClickLimitExceededException(String code) {
        super("Лимит переходов исчерпан: " + code);
    }
}
