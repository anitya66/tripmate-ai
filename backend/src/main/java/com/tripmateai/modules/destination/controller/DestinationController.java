
package com.tripmateai.modules.destination.controller;

import com.tripmateai.common.response.ApiResponse;

import com.tripmateai.modules.destination.dto.CreateDestinationRequest;
import com.tripmateai.modules.destination.dto.DestinationResponse;
import com.tripmateai.modules.destination.dto.UpdateDestinationRequest;
import com.tripmateai.modules.destination.entity.DestinationCategory;
import com.tripmateai.modules.destination.service.DestinationService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/v1/destinations")
@RequiredArgsConstructor
public class DestinationController {

    private final DestinationService destinationService;

    // CREATE DESTINATION
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<DestinationResponse> createDestination(
            @Valid @RequestBody CreateDestinationRequest request
    ) {

        DestinationResponse response =
                destinationService.createDestination(request);

        return new ApiResponse<>(
                true,
                "Destination created successfully.",
                response
        );
    }

    // GET DESTINATIONS WITH FILTERS, SEARCH, PAGINATION AND SORTING
    @GetMapping
    public ApiResponse<Page<DestinationResponse>> getDestinations(

            @RequestParam(required = false)
            String search,

            @RequestParam(required = false)
            String country,

            @RequestParam(required = false)
            String city,

            @RequestParam(required = false)
            DestinationCategory category,

            @RequestParam(required = false)
            BigDecimal maxCost,

            @RequestParam(defaultValue = "0")
            int page,

            @RequestParam(defaultValue = "10")
            int size,

            @RequestParam(defaultValue = "name")
            String sortBy,

            @RequestParam(defaultValue = "ASC")
            String direction

    ) {

        Page<DestinationResponse> destinations =
                destinationService.getDestinations(
                        search,
                        country,
                        city,
                        category,
                        maxCost,
                        page,
                        size,
                        sortBy,
                        direction
                );

        return new ApiResponse<>(
                true,
                "Destinations fetched successfully.",
                destinations
        );
    }

    // GET DESTINATION DETAILS BY SLUG
    @GetMapping("/{slug}")
    public ApiResponse<DestinationResponse> getDestinationBySlug(
            @PathVariable String slug
    ) {

        DestinationResponse response =
                destinationService.getDestinationBySlug(slug);

        return new ApiResponse<>(
                true,
                "Destination details fetched successfully.",
                response
        );
    }

    // UPDATE DESTINATION
    @PutMapping("/{id}")
    public ApiResponse<DestinationResponse> updateDestination(
            @PathVariable Long id,
            @Valid @RequestBody UpdateDestinationRequest request
    ) {

        DestinationResponse response =
                destinationService.updateDestination(id, request);

        return new ApiResponse<>(
                true,
                "Destination updated successfully.",
                response
        );
    }

    // SOFT DELETE DESTINATION
    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteDestination(
            @PathVariable Long id
    ) {

        destinationService.deleteDestination(id);

        return new ApiResponse<>(
                true,
                "Destination deactivated successfully.",
                null
        );
    }
}
