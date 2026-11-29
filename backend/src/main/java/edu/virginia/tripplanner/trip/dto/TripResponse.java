package edu.virginia.tripplanner.trip.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record TripResponse(
        int tripId,
        String tripName,
        String description,
        LocalDate startDate,
        LocalDate endDate,
        String myRole,         
        int memberCount,        
        int cityCount,          
        BigDecimal totalCost    
) {}
