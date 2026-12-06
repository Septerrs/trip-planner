package edu.virginia.tripplanner.Place;

import java.math.BigDecimal;

public record PlaceSearch(Integer cityId, String type, BigDecimal minRating,
                          String maxPrice, Integer categoryId, String q,
                          String sort) {}