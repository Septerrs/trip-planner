package edu.virginia.tripplanner.Place;

import java.math.BigDecimal;
import java.util.List;

public record PlaceResponse(
        int placeId,
        String name,
        String description,
        String placeType,
        String priceRange,        
        BigDecimal rating,        
        String street,
        String postalCode,
        int cityId,
        String cityName,
        String country,
        List<String> categories  
) {}