package edu.virginia.tripplanner.Place;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PlaceController {

    private final PlaceService placeService;

    public PlaceController(PlaceService placeService) {
        this.placeService = placeService;
    }

    @GetMapping("/api/places")
    public List<PlaceResponse> search(@RequestParam(name = "cityId",     required = false) Integer cityId,
                                      @RequestParam(name = "type",       required = false) String type,
                                      @RequestParam(name = "minRating",  required = false) BigDecimal minRating,
                                      @RequestParam(name = "maxPrice",   required = false) String maxPrice,
                                      @RequestParam(name = "categoryId", required = false) Integer categoryId,
                                      @RequestParam(name = "q",          required = false) String q,
                                      @RequestParam(name = "sort",       required = false) String sort) {
        return placeService.search(cityId, type, minRating, maxPrice, categoryId, q, sort);
    }

    @GetMapping("/api/categories")
    public List<CategoryResponse> categories() {
        return placeService.categories();
    }
}