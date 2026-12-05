package edu.virginia.tripplanner.Place;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import edu.virginia.tripplanner.common.ApiException;

@Service
public class PlaceService {

    static final Set<String> PLACE_TYPES = Set.of(
            "restaurant", "attraction", "hotel", "museum", "park", "shop", "nightlife", "transport");

    private final PlaceRepository places;

    public PlaceService(PlaceRepository places) {
        this.places = places;
    }

    public List<PlaceResponse> search(Integer cityId, String type, BigDecimal minRating,
                                      String maxPrice, Integer categoryId, String q, String sort) {
        type = blankToNull(type);
        maxPrice = blankToNull(maxPrice);
        q = blankToNull(q);
        sort = blankToNull(sort) == null ? "rating" : sort.trim();

        if (type != null && !PLACE_TYPES.contains(type)) {
            throw bad("type must be one of: " + String.join(", ", PLACE_TYPES.stream().sorted().toList()));
        }
        if (minRating != null && (minRating.signum() < 0 || minRating.compareTo(BigDecimal.valueOf(5)) > 0)) {
            throw bad("minRating must be between 0 and 5");
        }
        if (maxPrice != null && !maxPrice.matches("\\${1,4}")) {
            throw bad("maxPrice must be $, $$, $$$ or $$$$");
        }
        if (q != null && q.length() > 100) {
            throw bad("Search text is too long");
        }
        if (!PlaceRepository.ORDER_BY.containsKey(sort)) {
            throw bad("sort must be rating, price or name");
        }

        return places.search(new PlaceSearch(cityId, type, minRating, maxPrice, categoryId, q, sort));
    }

    public List<CategoryResponse> categories() {
        return places.findCategories();
    }

    private static String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }

    private static ApiException bad(String msg) {
        return new ApiException(HttpStatus.BAD_REQUEST, msg);
    }
}