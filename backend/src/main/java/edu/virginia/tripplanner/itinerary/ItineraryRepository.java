package edu.virginia.tripplanner.itinerary;

import java.sql.Date;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import edu.virginia.tripplanner.itinerary.dto.ItineraryResponse;

@Repository
public class ItineraryRepository {

    private final NamedParameterJdbcTemplate jdbc;

    public ItineraryRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static final String SELECT_STOP = """
            SELECT i.itinerary_id, i.trip_id, i.city_id, c.city_name, c.region, c.country,
                   i.arrival_date, i.departure_date, i.notes,
                   DATEDIFF(i.departure_date, i.arrival_date) AS nights,
                   (SELECT COUNT(*) FROM Itinerary_item it
                     WHERE it.itinerary_id = i.itinerary_id) AS activity_count
            FROM Itinerary i
            JOIN City c ON c.city_id = i.city_id
            WHERE i.trip_id = :tripId
            """;

    private static final RowMapper<ItineraryResponse> STOP_MAPPER = (rs, rowNum) -> new ItineraryResponse(
            rs.getInt("itinerary_id"),
            rs.getInt("trip_id"),
            rs.getInt("city_id"),
            rs.getString("city_name"),
            rs.getString("region"),
            rs.getString("country"),
            rs.getObject("arrival_date", LocalDate.class),
            rs.getObject("departure_date", LocalDate.class),
            rs.getString("notes"),
            rs.getInt("nights"),
            rs.getInt("activity_count"));

    public List<ItineraryResponse> findByTrip(int tripId) {
        return jdbc.query(SELECT_STOP + " ORDER BY i.arrival_date, i.itinerary_id",
                Map.of("tripId", tripId), STOP_MAPPER);
    }


    public Optional<ItineraryResponse> findOne(int tripId, int itineraryId) {
        return jdbc.query(SELECT_STOP + " AND i.itinerary_id = :itineraryId",
                Map.of("tripId", tripId, "itineraryId", itineraryId), STOP_MAPPER)
                .stream().findFirst();
    }

    public boolean cityExists(int cityId) {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM City WHERE city_id = :cityId",
                Map.of("cityId", cityId), Integer.class);
        return n != null && n > 0;
    }

    public int countItemsOutside(int itineraryId, LocalDate arrival, LocalDate departure) {
        Integer n = jdbc.queryForObject("""
                SELECT COUNT(*) FROM Itinerary_item
                WHERE itinerary_id = :id
                  AND (scheduled_date < :arrival OR scheduled_date > :departure)
                """, new MapSqlParameterSource()
                        .addValue("id", itineraryId)
                        .addValue("arrival", Date.valueOf(arrival))
                        .addValue("departure", Date.valueOf(departure)), Integer.class);
        return n == null ? 0 : n;
    }

    public int countItemsWithPlaceOutsideCity(int itineraryId, int cityId) {
        Integer n = jdbc.queryForObject("""
                SELECT COUNT(*) FROM Itinerary_item it
                JOIN Place p ON p.place_id = it.place_id
                WHERE it.itinerary_id = :id AND p.city_id <> :cityId
                """, Map.of("id", itineraryId, "cityId", cityId), Integer.class);
        return n == null ? 0 : n;
    }

    public int insert(int tripId, int cityId, LocalDate arrival, LocalDate departure, String notes) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update("""
                INSERT INTO Itinerary (arrival_date, departure_date, notes, trip_id, city_id)
                VALUES (:arrival, :departure, :notes, :tripId, :cityId)
                """, new MapSqlParameterSource()
                        .addValue("arrival", Date.valueOf(arrival))
                        .addValue("departure", Date.valueOf(departure))
                        .addValue("notes", notes)
                        .addValue("tripId", tripId)
                        .addValue("cityId", cityId),
                keyHolder, new String[] {"itinerary_id"});
        return keyHolder.getKey().intValue();
    }

    public void update(int itineraryId, int cityId, LocalDate arrival, LocalDate departure, String notes) {
        jdbc.update("""
                UPDATE Itinerary
                SET city_id = :cityId, arrival_date = :arrival, departure_date = :departure, notes = :notes
                WHERE itinerary_id = :id
                """, new MapSqlParameterSource()
                        .addValue("cityId", cityId)
                        .addValue("arrival", Date.valueOf(arrival))
                        .addValue("departure", Date.valueOf(departure))
                        .addValue("notes", notes)
                        .addValue("id", itineraryId));
    }
    public void delete(int itineraryId) {
        jdbc.update("DELETE FROM Itinerary WHERE itinerary_id = :id", Map.of("id", itineraryId));
    }
}
