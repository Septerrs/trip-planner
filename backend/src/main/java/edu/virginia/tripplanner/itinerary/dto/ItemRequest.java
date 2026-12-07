package edu.virginia.tripplanner.itinerary.dto;

import java.time.LocalDate;
import java.time.LocalTime;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ItemRequest(
        @NotBlank
        @Pattern(regexp = "meal|activity|sightseeing|lodging|transport|shopping|other",message = "must be one of: meal, activity, sightseeing, lodging, transport, shopping, other")
        String itemType,
        @NotNull LocalDate scheduledDate,
        LocalTime startTime,            
        LocalTime endTime,               
        @Size(max = 2000) String notes,
        @Size(max = 150) String placeName,
        Integer placeId                  
) {
    public ItemRequest {
        itemType = itemType == null ? null : itemType.trim();
        notes = (notes == null || notes.isBlank()) ? null : notes.trim();
        placeName = (placeName == null || placeName.isBlank()) ? null : placeName.trim();
    }
}
