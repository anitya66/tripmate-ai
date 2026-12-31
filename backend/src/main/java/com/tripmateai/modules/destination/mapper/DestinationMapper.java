package com.tripmateai.modules.destination.mapper;

import com.tripmateai.modules.destination.dto.CreateDestinationRequest;
import com.tripmateai.modules.destination.dto.DestinationResponse;
import com.tripmateai.modules.destination.dto.UpdateDestinationRequest;
import com.tripmateai.modules.destination.entity.Destination;

import org.springframework.stereotype.Component;

@Component
public class DestinationMapper {

    // Convert create request into entity.
    public Destination toEntity(CreateDestinationRequest request) {

        Destination destination = new Destination();

        destination.setName(request.name());
        destination.setSlug(request.slug());
        destination.setCity(request.city());
        destination.setCountry(request.country());
        destination.setCountryCode(request.countryCode().toUpperCase());
        destination.setShortDescription(request.shortDescription());
        destination.setDescription(request.description());
        destination.setCategory(request.category());
        destination.setBestTimeToVisit(request.bestTimeToVisit());
        destination.setAverageCostPerDay(request.averageCostPerDay());
        destination.setCurrencyCode(
                request.currencyCode() == null
                        ? null
                        : request.currencyCode().toUpperCase()
        );
        destination.setLatitude(request.latitude());
        destination.setLongitude(request.longitude());
        destination.setCoverImageUrl(request.coverImageUrl());

        return destination;
    }

    // Update existing entity.
    public void updateEntity(
            UpdateDestinationRequest request,
            Destination destination
    ) {

        destination.setName(request.name());
        destination.setSlug(request.slug());
        destination.setCity(request.city());
        destination.setCountry(request.country());
        destination.setCountryCode(request.countryCode().toUpperCase());
        destination.setShortDescription(request.shortDescription());
        destination.setDescription(request.description());
        destination.setCategory(request.category());
        destination.setBestTimeToVisit(request.bestTimeToVisit());
        destination.setAverageCostPerDay(request.averageCostPerDay());

        destination.setCurrencyCode(
                request.currencyCode() == null
                        ? null
                        : request.currencyCode().toUpperCase()
        );

        destination.setLatitude(request.latitude());
        destination.setLongitude(request.longitude());
        destination.setCoverImageUrl(request.coverImageUrl());

        if (request.active() != null) {
            destination.setActive(request.active());
        }
    }

    // Convert entity into response DTO.
    public DestinationResponse toResponse(Destination destination) {

        return new DestinationResponse(
                destination.getId(),
                destination.getName(),
                destination.getSlug(),
                destination.getCity(),
                destination.getCountry(),
                destination.getCountryCode(),
                destination.getShortDescription(),
                destination.getDescription(),
                destination.getCategory(),
                destination.getBestTimeToVisit(),
                destination.getAverageCostPerDay(),
                destination.getCurrencyCode(),
                destination.getLatitude(),
                destination.getLongitude(),
                destination.getCoverImageUrl(),
                destination.isActive(),
                destination.getCreatedAt(),
                destination.getUpdatedAt()
        );
    }
}