package edu.virginia.tripplanner.itinerary;

import java.sql.Date;
import java.sql.Time;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import edu.virginia.tripplanner.itinerary.dto.ItemRequest;
import edu.virginia.tripplanner.itinerary.dto.ItemResponse;
import edu.virginia.tripplanner.itinerary.dto.ItemResponse.PlaceRef;

@Repository
public class ItemRepository {

    private final NamedParameterJdbcTemplate jdbc;

    public ItemRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static final String SELECT_ITEM = """
            SELECT it.itinerary_id, it.item_no, it.item_type, it.scheduled_date,
                   it.start_time, it.end_time, it.notes, it.place_name,
                   p.place_id, p.name AS catalog_place_name, p.place_type, p.price_range, p.rating, p.street,
                   i.departure_date
            FROM Itinerary_item it
            JOIN Itinerary i ON i.itinerary_id = it.itinerary_id
            LEFT JOIN Place p ON p.place_id = it.place_id
            WHERE it.itinerary_id = :itineraryId
            """;

    private static final RowMapper<ItemResponse> ITEM_MAPPER = (rs, rowNum) -> {
        Integer placeId = rs.getObject("place_id", Integer.class);
        PlaceRef place = placeId == null ? null : new PlaceRef(
                placeId,
                rs.getString("catalog_place_name"),
                rs.getString("place_type"),
                rs.getString("price_range"),
                rs.getBigDecimal("rating"),
                rs.getString("street"));
        String type = rs.getString("item_type");
        return new ItemResponse(
                rs.getInt("itinerary_id"),
                rs.getInt("item_no"),
                type,
                rs.getObject("scheduled_date", LocalDate.class),
                rs.getObject("start_time", LocalTime.class),
                rs.getObject("end_time", LocalTime.class),
                rs.getString("notes"),
                rs.getString("place_name"),
                place,
                "lodging".equals(type) ? rs.getObject("departure_date", LocalDate.class) : null);
    };

    public List<ItemResponse> findByStop(int itineraryId) {
        return jdbc.query(SELECT_ITEM
                        + " ORDER BY it.scheduled_date, it.start_time IS NOT NULL, it.start_time, it.item_no",
                Map.of("itineraryId", itineraryId), ITEM_MAPPER);
    }

    public Optional<ItemResponse> findOne(int itineraryId, int itemNo) {
        return jdbc.query(SELECT_ITEM + " AND it.item_no = :itemNo",
                Map.of("itineraryId", itineraryId, "itemNo", itemNo), ITEM_MAPPER)
                .stream().findFirst();
    }

    public Optional<Integer> findPlaceCity(int placeId) {
        return jdbc.queryForList("SELECT city_id FROM Place WHERE place_id = :placeId",
                Map.of("placeId", placeId), Integer.class).stream().findFirst();
    }


    public void lockStop(int itineraryId) {
        jdbc.queryForList("SELECT itinerary_id FROM Itinerary WHERE itinerary_id = :id FOR UPDATE",
                Map.of("id", itineraryId), Integer.class);
    }

    public int nextItemNo(int itineraryId) {
        Integer next = jdbc.queryForObject(
                "SELECT COALESCE(MAX(item_no), 0) + 1 FROM Itinerary_item WHERE itinerary_id = :id",
                Map.of("id", itineraryId), Integer.class);
        return next == null ? 1 : next;
    }

    public void insert(int itineraryId, int itemNo, ItemRequest req) {
        jdbc.update("""
                INSERT INTO Itinerary_item
                  (itinerary_id, item_no, item_type, scheduled_date, start_time, end_time, notes, place_id, place_name)
                VALUES (:itineraryId, :itemNo, :itemType, :date, :start, :end, :notes, :placeId, :placeName)
                """, params(req).addValue("itineraryId", itineraryId).addValue("itemNo", itemNo));
    }

    public void update(int itineraryId, int itemNo, ItemRequest req) {
        jdbc.update("""
                UPDATE Itinerary_item
                SET item_type = :itemType, scheduled_date = :date, start_time = :start,
                    end_time = :end, notes = :notes, place_id = :placeId, place_name = :placeName
                WHERE itinerary_id = :itineraryId AND item_no = :itemNo
                """, params(req).addValue("itineraryId", itineraryId).addValue("itemNo", itemNo));
    }

    public void delete(int itineraryId, int itemNo) {
        jdbc.update("DELETE FROM Itinerary_item WHERE itinerary_id = :itineraryId AND item_no = :itemNo",
                Map.of("itineraryId", itineraryId, "itemNo", itemNo));
    }

    private MapSqlParameterSource params(ItemRequest req) {
        return new MapSqlParameterSource()
                .addValue("itemType", req.itemType())
                .addValue("date", Date.valueOf(req.scheduledDate()))
                .addValue("start", req.startTime() == null ? null : Time.valueOf(req.startTime()), Types.TIME)
                .addValue("end", req.endTime() == null ? null : Time.valueOf(req.endTime()), Types.TIME)
                .addValue("notes", req.notes())
                .addValue("placeName", req.placeName())
                .addValue("placeId", req.placeId(), Types.INTEGER);
    }
}
