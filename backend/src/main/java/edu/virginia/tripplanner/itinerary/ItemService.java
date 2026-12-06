package edu.virginia.tripplanner.itinerary;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import edu.virginia.tripplanner.common.ApiException;
import edu.virginia.tripplanner.common.TripAccess;
import edu.virginia.tripplanner.itinerary.dto.ItemRequest;
import edu.virginia.tripplanner.itinerary.dto.ItemResponse;
import edu.virginia.tripplanner.itinerary.dto.ItineraryResponse;

@Service
public class ItemService {

    private final ItemRepository items;
    private final ItineraryRepository stops;
    private final TripAccess tripAccess;

    public ItemService(ItemRepository items, ItineraryRepository stops, TripAccess tripAccess) {
        this.items = items;
        this.stops = stops;
        this.tripAccess = tripAccess;
    }

    public List<ItemResponse> list(int tripId, int itineraryId, int me) {
        tripAccess.requireMember(tripId, me);
        requireStop(tripId, itineraryId);
        return items.findByStop(itineraryId);
    }

    public ItemResponse get(int tripId, int itineraryId, int itemNo, int me) {
        tripAccess.requireMember(tripId, me);
        requireStop(tripId, itineraryId);
        return find(itineraryId, itemNo);
    }

    @Transactional
    public ItemResponse create(int tripId, int itineraryId, ItemRequest req, int me) {
        tripAccess.requireOwner(tripId, me);
        ItineraryResponse stop = requireStop(tripId, itineraryId);
        validate(req, stop);

        items.lockStop(itineraryId);                    
        int itemNo = items.nextItemNo(itineraryId);     
        items.insert(itineraryId, itemNo, req);
        return find(itineraryId, itemNo);
    }

    @Transactional
    public ItemResponse update(int tripId, int itineraryId, int itemNo, ItemRequest req, int me) {
        tripAccess.requireOwner(tripId, me);
        ItineraryResponse stop = requireStop(tripId, itineraryId);
        find(itineraryId, itemNo);                      
        validate(req, stop);
        items.update(itineraryId, itemNo, req);
        return find(itineraryId, itemNo);
    }

    @Transactional
    public void delete(int tripId, int itineraryId, int itemNo, int me) {
        tripAccess.requireOwner(tripId, me);
        requireStop(tripId, itineraryId);
        find(itineraryId, itemNo);
        items.delete(itineraryId, itemNo);
    }

    private ItineraryResponse requireStop(int tripId, int itineraryId) {
        return stops.findOne(tripId, itineraryId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Stop not found"));
    }

    private ItemResponse find(int itineraryId, int itemNo) {
        return items.findOne(itineraryId, itemNo)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Activity not found"));
    }

    private void validate(ItemRequest req, ItineraryResponse stop) {
        if (req.scheduledDate().isBefore(stop.arrivalDate()) || req.scheduledDate().isAfter(stop.departureDate())) {
            throw bad("Activity date must be within the stop's dates ("
                    + stop.arrivalDate() + " to " + stop.departureDate() + ")");
        }
        if (req.startTime() != null && req.endTime() != null && !req.endTime().isAfter(req.startTime())) {
            throw bad("End time must be after the start time");   
        }
        if (req.placeId() != null) {
            int placeCity = items.findPlaceCity(req.placeId())
                    .orElseThrow(() -> bad("Place not found"));
            if (placeCity != stop.cityId()) {
                throw bad("That place isn't in " + stop.cityName() + " – pick a place in this stop's city");
            }
        }
    }

    private static ApiException bad(String msg) {
        return new ApiException(HttpStatus.BAD_REQUEST, msg);
    }
}
