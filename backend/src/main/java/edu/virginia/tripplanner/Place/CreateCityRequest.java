package edu.virginia.tripplanner.Place;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateCityRequest(
        @NotBlank @Size(max = 100) String cityName,
        @Size(max = 100) String region,
        @NotBlank @Size(max = 100) String country
) {
    public CreateCityRequest {
        cityName = cityName == null ? null : cityName.trim();
        region = region == null || region.isBlank() ? null : region.trim();
        country = country == null ? null : country.trim();
    }
}