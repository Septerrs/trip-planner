package edu.virginia.tripplanner.itinerary;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import edu.virginia.tripplanner.common.ApiException;
import edu.virginia.tripplanner.common.TripAccess;
import edu.virginia.tripplanner.itinerary.dto.ItineraryRequest;
import edu.virginia.tripplanner.itinerary.dto.ItineraryResponse;

@Service
public class ItineraryService {

    private final ItineraryRepository stops;
    private final TripAccess tripAccess;

    public ItineraryService(ItineraryRepository stops, TripAccess tripAccess) {
        this.stops = stops;
        this.tripAccess = tripAccess;
    }

    public List<ItineraryResponse> list(int tripId, int me) {
        tripAccess.requireMember(tripId, me);
        return stops.findByTrip(tripId);
    }

    public ItineraryResponse get(int tripId, int itineraryId, int me) {
        tripAccess.requireMember(tripId, me);
        return find(tripId, itineraryId);
    }

    @Transactional
    public ItineraryResponse create(int tripId, ItineraryRequest req, int me) {
        tripAccess.requireOwner(tripId, me);
        validate(req);
        int id = stops.insert(tripId, req.cityId(), req.arrivalDate(), req.departureDate(), req.notes());
        return find(tripId, id);
    }

    @Transactional
    public ItineraryResponse update(int tripId, int itineraryId, ItineraryRequest req, int me) {
        tripAccess.requireOwner(tripId, me);
        find(tripId, itineraryId);                       
        validate(req);

        if (stops.countItemsOutside(itineraryId, req.arrivalDate(), req.departureDate()) > 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "New stop dates would leave some activities outside the stop");
        }
        if (stops.countItemsWithPlaceOutsideCity(itineraryId, req.cityId()) > 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Can't change the city: some activities are at places in the current city");
        }
        stops.update(itineraryId, req.cityId(), req.arrivalDate(), req.departureDate(), req.notes());
        return find(tripId, itineraryId);
    }

    @Transactional
    public void delete(int tripId, int itineraryId, int me) {
        tripAccess.requireOwner(tripId, me);
        find(tripId, itineraryId);
        stops.delete(itineraryId);
    }

    private ItineraryResponse find(int tripId, int itineraryId) {
        return stops.findOne(tripId, itineraryId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Stop not found"));
    }

    private void validate(ItineraryRequest req) {
        if (req.departureDate().isBefore(req.arrivalDate())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Departure date must be on or after the arrival date");
        }
        if (!stops.cityExists(req.cityId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "City not found");
        }
    }
}
