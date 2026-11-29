package edu.virginia.tripplanner.trip.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TripRequest(
        @NotBlank @Size(max = 100) String tripName,
        @Size(max = 2000) String description,
        @NotNull LocalDate startDate,
        @NotNull LocalDate endDate
) {
    public TripRequest {
        tripName = tripName == null ? null : tripName.trim();
        description = (description == null || description.isBlank()) ? null : description.trim();
    }
}
