package com.linkshortener.core.service.exception;

public final class NotLinkOwnerException extends LinkServiceException {

    public NotLinkOwnerException(String code) {
        super("Операция запрещена: ссылка " + code + " принадлежит другому пользователю");
    }
}
