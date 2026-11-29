package edu.virginia.tripplanner.trip;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import edu.virginia.tripplanner.common.ApiException;
import edu.virginia.tripplanner.trip.dto.TripRequest;
import edu.virginia.tripplanner.trip.dto.TripResponse;
import edu.virginia.tripplanner.common.TripAccess;

@Service
public class TripService {

    private final TripRepository trips;
    private final TripAccess tripAccess;
    public TripService(TripRepository trips, TripAccess tripAccess) {
        this.trips = trips;
        this.tripAccess = tripAccess;
    }
    public List<TripResponse> listMyTrips(int userId) {
        return trips.findTripsForUser(userId);
    }

    public TripResponse getTrip(int tripId, int userId) {
        return trips.findTripForUser(tripId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Trip not found"));
    }

    @Transactional
    public TripResponse createTrip(TripRequest req, int userId) {
        checkDates(req);
        int tripId = trips.createTrip(req.tripName(), req.description(),
                req.startDate(), req.endDate(), userId);
        return getTrip(tripId, userId);
    }
        @Transactional
    public TripResponse updateTrip(int tripId, TripRequest req, int userId) {
        tripAccess.requireOwner(tripId, userId);  
        checkDates(req);
        trips.updateTrip(tripId, req.tripName(), req.description(), req.startDate(), req.endDate());
        return getTrip(tripId, userId);
    }

    @Transactional
    public void deleteTrip(int tripId, int userId) {
        tripAccess.requireOwner(tripId, userId);
        trips.deleteTrip(tripId);
    }

    private void checkDates(TripRequest req) {
        if (req.endDate().isBefore(req.startDate())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "End date must be on or after the start date");
        }
    }
}
