package edu.virginia.tripplanner.itinerary.dto;
import java.time.LocalDate;
public record ItineraryResponse(
        int itineraryId,
        int tripId,
        int cityId,
        String cityName,
        String region,
        String country,
        LocalDate arrivalDate,
        LocalDate departureDate,
        String notes,
        int nights,         
        int activityCount    
) {}
