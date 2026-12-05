package edu.virginia.tripplanner.itinerary;

import java.util.List;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import edu.virginia.tripplanner.auth.AppUserPrincipal;
import edu.virginia.tripplanner.itinerary.dto.ItineraryRequest;
import edu.virginia.tripplanner.itinerary.dto.ItineraryResponse;

@RestController
@RequestMapping("/api/trips/{tripId}/itineraries")
public class ItineraryController {
    private final ItineraryService itineraryService;
    public ItineraryController(ItineraryService itineraryService) {
        this.itineraryService = itineraryService;
    }

    @GetMapping
    public List<ItineraryResponse> list(@PathVariable("tripId") int tripId,@AuthenticationPrincipal AppUserPrincipal me) {
        return itineraryService.list(tripId, me.getUserId());
    }

    @GetMapping("/{itineraryId}")
    public ItineraryResponse get(@PathVariable("tripId") int tripId,@PathVariable("itineraryId") int itineraryId,@AuthenticationPrincipal AppUserPrincipal me) {
        return itineraryService.get(tripId, itineraryId, me.getUserId());
    }

    @PostMapping
    public ResponseEntity<ItineraryResponse> create(@PathVariable("tripId") int tripId,@Valid @RequestBody ItineraryRequest body, @AuthenticationPrincipal AppUserPrincipal me) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(itineraryService.create(tripId, body, me.getUserId()));
    }

    @PutMapping("/{itineraryId}")
    public ItineraryResponse update(@PathVariable("tripId") int tripId,@PathVariable("itineraryId") int itineraryId,@Valid @RequestBody ItineraryRequest body,@AuthenticationPrincipal AppUserPrincipal me) {
        return itineraryService.update(tripId, itineraryId, body, me.getUserId());
    }

    @DeleteMapping("/{itineraryId}")
    public ResponseEntity<Void> delete(@PathVariable("tripId") int tripId,@PathVariable("itineraryId") int itineraryId,@AuthenticationPrincipal AppUserPrincipal me) {
        itineraryService.delete(tripId, itineraryId, me.getUserId());
        return ResponseEntity.noContent().build();
    }
}