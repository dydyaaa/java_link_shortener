package com.linkshortener.infra.storage;

import com.linkshortener.core.model.User;
import com.linkshortener.core.repository.UserRepository;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public final class InMemoryUserRepository implements UserRepository {

    private final ConcurrentMap<UUID, User> usersById = new ConcurrentHashMap<>();

    @Override
    public void save(User user) {
        usersById.put(user.id(), user);
    }

    @Override
    public Optional<User> findById(UUID id) {
        return Optional.ofNullable(usersById.get(id));
    }
}
