package edu.virginia.tripplanner.itinerary.dto;

import java.time.LocalDate;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
public record ItineraryRequest(@NotNull Integer cityId,@NotNull LocalDate arrivalDate,@NotNull LocalDate departureDate,@Size(max = 2000) String notes
) 
{
    public ItineraryRequest {
        notes = (notes == null || notes.isBlank()) ? null : notes.trim();
    }
}
