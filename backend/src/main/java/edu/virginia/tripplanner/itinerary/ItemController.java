package edu.virginia.tripplanner.itinerary;

import java.util.List;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import edu.virginia.tripplanner.auth.AppUserPrincipal;
import edu.virginia.tripplanner.itinerary.dto.ItemRequest;
import edu.virginia.tripplanner.itinerary.dto.ItemResponse;

@RestController
@RequestMapping("/api/trips/{tripId}/itineraries/{itineraryId}/items")
public class ItemController {

    private final ItemService itemService;

    public ItemController(ItemService itemService) {
        this.itemService = itemService;
    }

    @GetMapping
    public List<ItemResponse> list(@PathVariable("tripId") int tripId,
                                   @PathVariable("itineraryId") int itineraryId,
                                   @AuthenticationPrincipal AppUserPrincipal me) {
        return itemService.list(tripId, itineraryId, me.getUserId());
    }

    @GetMapping("/{itemNo}")
    public ItemResponse get(@PathVariable("tripId") int tripId,
                            @PathVariable("itineraryId") int itineraryId,
                            @PathVariable("itemNo") int itemNo,
                            @AuthenticationPrincipal AppUserPrincipal me) {
        return itemService.get(tripId, itineraryId, itemNo, me.getUserId());
    }

    @PostMapping
    public ResponseEntity<ItemResponse> create(@PathVariable("tripId") int tripId,
                                               @PathVariable("itineraryId") int itineraryId,
                                               @Valid @RequestBody ItemRequest body,
                                               @AuthenticationPrincipal AppUserPrincipal me) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(itemService.create(tripId, itineraryId, body, me.getUserId()));
    }

    @PutMapping("/{itemNo}")
    public ItemResponse update(@PathVariable("tripId") int tripId,
                               @PathVariable("itineraryId") int itineraryId,
                               @PathVariable("itemNo") int itemNo,
                               @Valid @RequestBody ItemRequest body,
                               @AuthenticationPrincipal AppUserPrincipal me) {
        return itemService.update(tripId, itineraryId, itemNo, body, me.getUserId());
    }

    @DeleteMapping("/{itemNo}")
    public ResponseEntity<Void> delete(@PathVariable("tripId") int tripId,
                                       @PathVariable("itineraryId") int itineraryId,
                                       @PathVariable("itemNo") int itemNo,
                                       @AuthenticationPrincipal AppUserPrincipal me) {
        itemService.delete(tripId, itineraryId, itemNo, me.getUserId());
        return ResponseEntity.noContent().build();
    }
}
