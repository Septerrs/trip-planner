package edu.virginia.tripplanner.Profile;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.stereotype.Repository;

@Repository
public class ProfileRepository {

    private final NamedParameterJdbcTemplate jdbc;

    public ProfileRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record UserRow(int userId, String firstName, String lastName, String email) {}

    public Optional<UserRow> findUser(int userId) {
        return jdbc.query("""
                SELECT user_id, first_name, last_name, email
                FROM User_public WHERE user_id = :userId
                """, Map.of("userId", userId),
                (rs, i) -> new UserRow(rs.getInt("user_id"), rs.getString("first_name"),
                        rs.getString("last_name"), rs.getString("email")))
                .stream().findFirst();
    }

    public List<String> findPhones(int userId) {
        return jdbc.queryForList("SELECT phone FROM User_phone WHERE user_id = :userId ORDER BY phone",
                Map.of("userId", userId), String.class);
    }


    public List<String> findPhonesOwnedByOthers(Collection<String> phones, int userId) {
        if (phones.isEmpty()) return List.of();
        return jdbc.queryForList("""
                SELECT phone FROM User_phone
                WHERE phone IN (:phones) AND user_id <> :userId
                """, new MapSqlParameterSource()
                        .addValue("phones", phones)
                        .addValue("userId", userId), String.class);
    }

    public void updateName(int userId, String firstName, String lastName) {
        jdbc.update("UPDATE `User` SET first_name = :first, last_name = :last WHERE user_id = :userId",
                new MapSqlParameterSource()
                        .addValue("first", firstName)
                        .addValue("last", lastName)
                        .addValue("userId", userId));
    }

    public void deletePhones(int userId) {
        jdbc.update("DELETE FROM User_phone WHERE user_id = :userId", Map.of("userId", userId));
    }

    public void insertPhones(int userId, List<String> phones) {
        SqlParameterSource[] batch = phones.stream()
                .map(p -> new MapSqlParameterSource().addValue("phone", p).addValue("userId", userId))
                .toArray(SqlParameterSource[]::new);
        jdbc.batchUpdate("INSERT INTO User_phone (phone, user_id) VALUES (:phone, :userId)", batch);
    }
}
