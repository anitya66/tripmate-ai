package com.tripmateai.modules.destination.dto;

import com.tripmateai.modules.destination.entity.DestinationCategory;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record DestinationResponse(

        Long id,
        String name,
        String slug,
        String city,
        String country,
        String countryCode,
        String shortDescription,
        String description,
        DestinationCategory category,
        String bestTimeToVisit,
        BigDecimal averageCostPerDay,
        String currencyCode,
        BigDecimal latitude,
        BigDecimal longitude,
        String coverImageUrl,
        boolean active,
        LocalDateTime createdAt,
        LocalDateTime updatedAt

) {}