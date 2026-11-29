package com.linkshortener.core.service;

import java.util.UUID;


public interface ShortCodeGenerator {

    String generate(UUID ownerId, String originalUrl, int attempt);
}
