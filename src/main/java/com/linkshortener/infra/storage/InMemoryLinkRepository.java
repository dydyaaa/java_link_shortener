package com.linkshortener.infra.storage;

import com.linkshortener.core.model.Link;
import com.linkshortener.core.repository.LinkRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public final class InMemoryLinkRepository implements LinkRepository {

    private final ConcurrentMap<String, Link> linksByCode = new ConcurrentHashMap<>();

    @Override
    public void save(Link link) {
        linksByCode.put(link.code(), link);
    }

    @Override
    public Optional<Link> findByCode(String code) {
        return Optional.ofNullable(linksByCode.get(code));
    }

    @Override
    public List<Link> findByOwnerId(UUID ownerId) {
        return linksByCode.values().stream()
                .filter(link -> link.isOwnedBy(ownerId))
                .toList();
    }

    @Override
    public void deleteByCode(String code) {
        linksByCode.remove(code);
    }

    @Override
    public List<Link> findAll() {
        return List.copyOf(linksByCode.values());
    }
}
