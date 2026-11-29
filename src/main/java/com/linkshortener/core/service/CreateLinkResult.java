package com.linkshortener.core.service;

import com.linkshortener.core.model.Link;
import com.linkshortener.core.model.User;

public record CreateLinkResult(User user, Link link, boolean newUser) {
}
