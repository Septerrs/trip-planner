package edu.virginia.tripplanner.itinerary.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

import com.fasterxml.jackson.annotation.JsonFormat;

public record ItemResponse(
        int itineraryId,
        int itemNo,
        String itemType,
        LocalDate scheduledDate,
        @JsonFormat(pattern = "HH:mm") LocalTime startTime,
        @JsonFormat(pattern = "HH:mm") LocalTime endTime,
        String notes,
        String placeName,
        PlaceRef place,             
        LocalDate checkOutDate      
) {
    public record PlaceRef(int placeId, String name, String placeType,
                           String priceRange, BigDecimal rating, String street) {}
}
