
package com.tripmateai.modules.destination.service;

import com.tripmateai.common.exception.ResourceNotFoundException;
import com.tripmateai.modules.destination.dto.CreateDestinationRequest;
import com.tripmateai.modules.destination.dto.DestinationResponse;
import com.tripmateai.modules.destination.dto.UpdateDestinationRequest;
import com.tripmateai.modules.destination.entity.Destination;
import com.tripmateai.modules.destination.entity.DestinationCategory;
import com.tripmateai.modules.destination.mapper.DestinationMapper;
import com.tripmateai.modules.destination.repository.DestinationRepository;

import jakarta.persistence.criteria.Predicate;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class DestinationService {

    private final DestinationRepository destinationRepository;
    private final DestinationMapper destinationMapper;

    // CREATE DESTINATION
    public DestinationResponse createDestination(
            CreateDestinationRequest request
    ) {

        if (destinationRepository.existsBySlug(request.slug())) {
            throw new IllegalArgumentException(
                    "Destination slug already exists."
            );
        }

        Destination destination = destinationMapper.toEntity(request);

        destination.setActive(true);

        Destination savedDestination =
                destinationRepository.save(destination);

        return destinationMapper.toResponse(savedDestination);
    }

    // GET DESTINATIONS WITH SEARCH, FILTER, PAGINATION AND SORTING
    @Transactional(readOnly = true)
    public Page<DestinationResponse> getDestinations(
            String search,
            String country,
            String city,
            DestinationCategory category,
            BigDecimal maxCost,
            int page,
            int size,
            String sortBy,
            String direction
    ) {

        if (page < 0) {
            throw new IllegalArgumentException(
                    "Page number cannot be negative."
            );
        }

        if (size < 1 || size > 100) {
            throw new IllegalArgumentException(
                    "Page size must be between 1 and 100."
            );
        }

        List<String> allowedSortFields = List.of(
                "name",
                "city",
                "country",
                "averageCostPerDay",
                "createdAt"
        );

        if (!allowedSortFields.contains(sortBy)) {
            throw new IllegalArgumentException(
                    "Invalid sort field."
            );
        }

        Sort.Direction sortDirection;

        try {
            sortDirection = Sort.Direction.fromString(direction);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(
                    "Sort direction must be ASC or DESC."
            );
        }

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(sortDirection, sortBy)
        );

        Specification<Destination> specification =
                buildSpecification(
                        search,
                        country,
                        city,
                        category,
                        maxCost
                );

        return destinationRepository
                .findAll(specification, pageable)
                .map(destinationMapper::toResponse);
    }

    // GET DESTINATION DETAILS BY SLUG
    @Transactional(readOnly = true)
    public DestinationResponse getDestinationBySlug(String slug) {

        Destination destination = destinationRepository
                .findBySlugAndActiveTrue(slug)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Destination not found."
                        )
                );

        return destinationMapper.toResponse(destination);
    }

    // UPDATE DESTINATION
    public DestinationResponse updateDestination(
            Long id,
            UpdateDestinationRequest request
    ) {

        Destination destination = destinationRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Destination not found."
                        )
                );

        if (destinationRepository.existsBySlugAndIdNot(
                request.slug(),
                id
        )) {
            throw new IllegalArgumentException(
                    "Destination slug already exists."
            );
        }

        destinationMapper.updateEntity(request, destination);

        Destination updatedDestination =
                destinationRepository.save(destination);

        return destinationMapper.toResponse(updatedDestination);
    }

    // SOFT DELETE DESTINATION
    public void deleteDestination(Long id) {

        Destination destination = destinationRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Destination not found."
                        )
                );

        destination.setActive(false);

        destinationRepository.save(destination);
    }

    // BUILD DYNAMIC FILTER SPECIFICATION
    private Specification<Destination> buildSpecification(
            String search,
            String country,
            String city,
            DestinationCategory category,
            BigDecimal maxCost
    ) {

        return (root, query, criteriaBuilder) -> {

            List<Predicate> predicates = new ArrayList<>();

            // Only active destinations.
            predicates.add(
                    criteriaBuilder.isTrue(root.get("active"))
            );

            // Search by destination name, city or country.
            if (search != null && !search.isBlank()) {

                String keyword = "%" +
                        search.trim().toLowerCase() + "%";

                Predicate namePredicate =
                        criteriaBuilder.like(
                                criteriaBuilder.lower(root.get("name")),
                                keyword
                        );

                Predicate cityPredicate =
                        criteriaBuilder.like(
                                criteriaBuilder.lower(root.get("city")),
                                keyword
                        );

                Predicate countryPredicate =
                        criteriaBuilder.like(
                                criteriaBuilder.lower(root.get("country")),
                                keyword
                        );

                predicates.add(
                        criteriaBuilder.or(
                                namePredicate,
                                cityPredicate,
                                countryPredicate
                        )
                );
            }

            // Filter by country.
            if (country != null && !country.isBlank()) {

                predicates.add(
                        criteriaBuilder.equal(
                                criteriaBuilder.lower(root.get("country")),
                                country.trim().toLowerCase()
                        )
                );
            }

            // Filter by city.
            if (city != null && !city.isBlank()) {

                predicates.add(
                        criteriaBuilder.equal(
                                criteriaBuilder.lower(root.get("city")),
                                city.trim().toLowerCase()
                        )
                );
            }

            // Filter by category.
            if (category != null) {

                predicates.add(
                        criteriaBuilder.equal(
                                root.get("category"),
                                category
                        )
                );
            }

            // Filter by maximum daily cost.
            if (maxCost != null) {

                predicates.add(
                        criteriaBuilder.lessThanOrEqualTo(
                                root.get("averageCostPerDay"),
                                maxCost
                        )
                );
            }

            return criteriaBuilder.and(
                    predicates.toArray(new Predicate[0])
            );
        };
    }
}
