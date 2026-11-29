package edu.virginia.tripplanner.common;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class TripAccess {
    private final NamedParameterJdbcTemplate jdbc;

    public TripAccess(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }
    /** Returns the user's role on the trip ("owner" or "member"), or 404 if they aren't in it. */
    public String requireMember(int tripId, int userId) {
        List<String> roles = jdbc.queryForList(
                "SELECT role FROM Joins WHERE trip_id = :tripId AND user_id = :userId",
                Map.of("tripId", tripId, "userId", userId),
                String.class);
        if (roles.isEmpty()) {
            // 404 instead of 403: don't reveal that the trip exists
            throw new ApiException(HttpStatus.NOT_FOUND, "Trip not found");
        }
        return roles.get(0);
    }

    /** 404 if not in the trip, 403 if a member but not the owner. */
    public void requireOwner(int tripId, int userId) {
        if (!"owner".equals(requireMember(tripId, userId))) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only the trip owner can do this");
        }
    }
}
