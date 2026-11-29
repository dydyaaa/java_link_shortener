package com.linkshortener.core.repository;

import com.linkshortener.core.model.Link;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LinkRepository {

    void save(Link link);

    Optional<Link> findByCode(String code);

    List<Link> findByOwnerId(UUID ownerId);

    void deleteByCode(String code);

    List<Link> findAll();
}
