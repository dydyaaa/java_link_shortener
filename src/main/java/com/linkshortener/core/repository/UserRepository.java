package com.linkshortener.core.repository;

import com.linkshortener.core.model.User;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository {

    void save(User user);

    Optional<User> findById(UUID id);
}
