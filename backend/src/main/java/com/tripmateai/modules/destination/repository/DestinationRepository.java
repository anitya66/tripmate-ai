package com.tripmateai.modules.destination.repository;

import com.tripmateai.modules.destination.entity.Destination;
import com.tripmateai.modules.destination.entity.DestinationCategory;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface DestinationRepository
        extends JpaRepository<Destination, Long>,
                JpaSpecificationExecutor<Destination> {

    // Find destination using its unique slug.
    Optional<Destination> findBySlugAndActiveTrue(String slug);

    // Check whether a slug already exists.
    boolean existsBySlug(String slug);

    // Check slug uniqueness excluding a particular destination.
    boolean existsBySlugAndIdNot(String slug, Long id);

    // Fetch active destinations with pagination.
    Page<Destination> findByActiveTrue(Pageable pageable);

    // Fetch active destinations by category.
    Page<Destination> findByCategoryAndActiveTrue(
        DestinationCategory category,
        Pageable pageable
    );
}