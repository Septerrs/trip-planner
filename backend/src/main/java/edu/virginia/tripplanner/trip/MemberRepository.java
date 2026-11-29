package edu.virginia.tripplanner.trip;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import edu.virginia.tripplanner.trip.dto.MemberResponse;

@Repository
public class MemberRepository {

    private final NamedParameterJdbcTemplate jdbc;

    public MemberRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static final String MEMBER_SELECT = """
            SELECT u.user_id, u.first_name, u.last_name, u.email, j.role
            FROM Joins j
            JOIN User_public u ON u.user_id = j.user_id
            WHERE j.trip_id = :tripId
            """;

    private static final RowMapper<MemberResponse> MEMBER_MAPPER = (rs, rowNum) -> new MemberResponse(
            rs.getInt("user_id"),
            rs.getString("first_name"),
            rs.getString("last_name"),
            rs.getString("email"),
            rs.getString("role"));

    public List<MemberResponse> findMembers(int tripId) {
        return jdbc.query(MEMBER_SELECT + " ORDER BY (j.role = 'owner') DESC, u.first_name, u.last_name", Map.of("tripId", tripId), MEMBER_MAPPER);
    }

    public Optional<MemberResponse> findMember(int tripId, int userId) {
        return jdbc.query(MEMBER_SELECT + " AND j.user_id = :userId",
                Map.of("tripId", tripId, "userId", userId), MEMBER_MAPPER).stream().findFirst();
    }

    public Optional<Integer> findUserIdByEmail(String email) {
        return jdbc.queryForList("SELECT user_id FROM User_public WHERE email = :email",
                Map.of("email", email), Integer.class).stream().findFirst();
    }

    public void addMember(int tripId, int userId) {
        jdbc.update("INSERT INTO Joins (user_id, trip_id, role) VALUES (:userId, :tripId, 'member')",
                Map.of("userId", userId, "tripId", tripId));
    }

    public boolean hasExpensesOnTrip(int tripId, int userId) {
        String sql = """
                SELECT
                  (SELECT COUNT(*) FROM Expense e
                    WHERE e.trip_id = :tripId AND e.user_id = :userId)
                + (SELECT COUNT(*) FROM Shares s
                    JOIN Expense e ON e.expense_id = s.expense_id
                    WHERE e.trip_id = :tripId AND s.user_id = :userId)
                """;
        Integer count = jdbc.queryForObject(sql, Map.of("tripId", tripId, "userId", userId), Integer.class);
        return count != null && count > 0;
    }

    public void removeMember(int tripId, int userId) {
        jdbc.update("DELETE FROM Joins WHERE trip_id = :tripId AND user_id = :userId",Map.of("tripId", tripId, "userId", userId));
    }
}
