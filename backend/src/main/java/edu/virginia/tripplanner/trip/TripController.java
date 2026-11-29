package edu.virginia.tripplanner.trip;

import java.util.List;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import edu.virginia.tripplanner.auth.AppUserPrincipal;
import edu.virginia.tripplanner.trip.dto.TripRequest;
import edu.virginia.tripplanner.trip.dto.TripResponse;

@RestController
@RequestMapping("/api/trips")
public class TripController {

    private final TripService tripService;

    public TripController(TripService tripService) {
        this.tripService = tripService;
    }

    @GetMapping
    public List<TripResponse> myTrips(@AuthenticationPrincipal AppUserPrincipal me) {
        return tripService.listMyTrips(me.getUserId());
    }

    @PostMapping
    public ResponseEntity<TripResponse> create(@Valid @RequestBody TripRequest body,@AuthenticationPrincipal AppUserPrincipal me) {
        TripResponse created = tripService.createTrip(body, me.getUserId());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/{tripId}")
    public TripResponse getTrip(@PathVariable int tripId,@AuthenticationPrincipal AppUserPrincipal me) {
        return tripService.getTrip(tripId, me.getUserId());
    }
    @PutMapping("/{tripId}")
    public TripResponse update(@PathVariable int tripId,@Valid @RequestBody TripRequest body,@AuthenticationPrincipal AppUserPrincipal me) {
        return tripService.updateTrip(tripId, body, me.getUserId());
    }

    @DeleteMapping("/{tripId}")
    public ResponseEntity<Void> delete(@PathVariable int tripId,@AuthenticationPrincipal AppUserPrincipal me) {
        tripService.deleteTrip(tripId, me.getUserId());
        return ResponseEntity.noContent().build();   
    }
}
