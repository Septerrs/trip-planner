package edu.virginia.tripplanner.trip;

import java.sql.Date;
import java.sql.Types;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.SqlOutParameter;
import org.springframework.jdbc.core.SqlParameter;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.simple.SimpleJdbcCall;
import org.springframework.stereotype.Repository;

import edu.virginia.tripplanner.trip.dto.TripResponse;

@Repository
public class TripRepository {

    private final NamedParameterJdbcTemplate jdbc;
    private final SimpleJdbcCall createTripCall;

    public TripRepository(NamedParameterJdbcTemplate jdbc, JdbcTemplate plainJdbc) {
        this.jdbc = jdbc;
        this.createTripCall = new SimpleJdbcCall(plainJdbc)
                .withProcedureName("create_trip")
                .withoutProcedureColumnMetaDataAccess()
                .declareParameters(
                        new SqlParameter("p_trip_name", Types.VARCHAR),
                        new SqlParameter("p_description", Types.LONGVARCHAR),
                        new SqlParameter("p_start_date", Types.DATE),
                        new SqlParameter("p_end_date", Types.DATE),
                        new SqlParameter("p_user_id", Types.INTEGER),
                        new SqlOutParameter("p_trip_id", Types.INTEGER));
    }

    
    private static final String TRIP_SELECT = """
            SELECT t.trip_id, t.trip_name, t.description, t.start_date, t.end_date,
                   j.role AS my_role,
                   (SELECT COUNT(*) FROM Joins j2 WHERE j2.trip_id = t.trip_id)                 AS member_count,
                   (SELECT COUNT(DISTINCT i.city_id) FROM Itinerary i WHERE i.trip_id = t.trip_id) AS city_count,
                   (SELECT COALESCE(SUM(e.amount), 0) FROM Expense e WHERE e.trip_id = t.trip_id) AS total_cost
            FROM Trip t
            JOIN Joins j ON j.trip_id = t.trip_id
            WHERE j.user_id = :userId
            """;

    private static final RowMapper<TripResponse> TRIP_MAPPER = (rs, rowNum) -> new TripResponse(
            rs.getInt("trip_id"),
            rs.getString("trip_name"),
            rs.getString("description"),
            rs.getObject("start_date", LocalDate.class),
            rs.getObject("end_date", LocalDate.class),
            rs.getString("my_role"),
            rs.getInt("member_count"),
            rs.getInt("city_count"),
            rs.getBigDecimal("total_cost"));

    public List<TripResponse> findTripsForUser(int userId) {
        return jdbc.query(TRIP_SELECT + " ORDER BY t.start_date, t.trip_id",
                Map.of("userId", userId), TRIP_MAPPER);
    }

    
    public Optional<TripResponse> findTripForUser(int tripId, int userId) {
        return jdbc.query(TRIP_SELECT + " AND t.trip_id = :tripId",
                Map.of("userId", userId, "tripId", tripId), TRIP_MAPPER)
                .stream().findFirst();
    }

    
    public int createTrip(String name, String description, LocalDate start, LocalDate end, int ownerId) {
        Map<String, Object> out = createTripCall.execute(new MapSqlParameterSource()
                .addValue("p_trip_name", name)
                .addValue("p_description", description)
                .addValue("p_start_date", Date.valueOf(start))
                .addValue("p_end_date", Date.valueOf(end))
                .addValue("p_user_id", ownerId));
        return ((Number) out.get("p_trip_id")).intValue();
    }

    public void updateTrip(int tripId, String name, String description, LocalDate start, LocalDate end) {
        String sql = """
                UPDATE Trip
                SET trip_name = :name, description = :description,
                    start_date = :start, end_date = :end
                WHERE trip_id = :tripId
                """;
        jdbc.update(sql, new MapSqlParameterSource()
                .addValue("name", name)
                .addValue("description", description)
                .addValue("start", Date.valueOf(start))
                .addValue("end", Date.valueOf(end))
                .addValue("tripId", tripId));
    }

    public void deleteTrip(int tripId) {
        jdbc.update("DELETE FROM Trip WHERE trip_id = :tripId", Map.of("tripId", tripId));
    }
}
