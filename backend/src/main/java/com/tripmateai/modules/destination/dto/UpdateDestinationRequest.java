package com.tripmateai.modules.destination.dto;

import com.tripmateai.modules.destination.entity.DestinationCategory;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record UpdateDestinationRequest(

        @NotBlank
        @Size(max = 150)
        String name,

        @NotBlank
        @Size(max = 180)
        @Pattern(regexp = "^[a-z0-9]+(?:-[a-z0-9]+)*$")
        String slug,

        @NotBlank
        @Size(max = 100)
        String city,

        @NotBlank
        @Size(max = 100)
        String country,

        @NotBlank
        @Size(min = 2, max = 2)
        String countryCode,

        @NotBlank
        @Size(max = 500)
        String shortDescription,

        @NotBlank
        String description,

        @NotNull
        DestinationCategory category,

        @Size(max = 150)
        String bestTimeToVisit,

        @DecimalMin("0.0")
        BigDecimal averageCostPerDay,

        @Size(min = 3, max = 3)
        String currencyCode,

        @DecimalMin("-90.0")
        @DecimalMax("90.0")
        BigDecimal latitude,

        @DecimalMin("-180.0")
        @DecimalMax("180.0")
        BigDecimal longitude,

        @Size(max = 1000)
        String coverImageUrl,

        Boolean active

) {}