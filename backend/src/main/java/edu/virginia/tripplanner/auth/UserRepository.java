package edu.virginia.tripplanner.auth;

import edu.virginia.tripplanner.auth.dto.UserResponse;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class UserRepository {

    private final NamedParameterJdbcTemplate jdbc;

    public UserRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record Credentials(int userId, String email, String passwordHash) {}

    public Optional<Credentials> findCredentialsByEmail(String email) {
        String sql = "SELECT user_id, email, password_hash FROM `User` WHERE email = :email";
        List<Credentials> rows = jdbc.query(sql, Map.of("email", email),
                (rs, rowNum) -> new Credentials(
                        rs.getInt("user_id"),
                        rs.getString("email"),
                        rs.getString("password_hash")));
        return rows.stream().findFirst();
    }

    public Optional<UserResponse> findPublicById(int userId) {
        String sql = "SELECT user_id, first_name, last_name, email FROM User_public WHERE user_id = :id";
        List<UserResponse> rows = jdbc.query(sql, Map.of("id", userId),
                (rs, rowNum) -> new UserResponse(
                        rs.getInt("user_id"),
                        rs.getString("first_name"),
                        rs.getString("last_name"),
                        rs.getString("email")));
        return rows.stream().findFirst();
    }

    public boolean emailExists(String email) {
        String sql = "SELECT COUNT(*) FROM `User` WHERE email = :email";
        Integer count = jdbc.queryForObject(sql, Map.of("email", email), Integer.class);
        return count != null && count > 0;
    }

    public int insert(String firstName, String lastName, String email, String passwordHash) {
        String sql = """
                INSERT INTO `User` (first_name, last_name, email, password_hash)
                VALUES (:firstName, :lastName, :email, :passwordHash)
                """;
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("firstName", firstName)
                .addValue("lastName", lastName)
                .addValue("email", email)
                .addValue("passwordHash", passwordHash);
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(sql, params, keyHolder, new String[] {"user_id"});
        return keyHolder.getKey().intValue();
    }
}