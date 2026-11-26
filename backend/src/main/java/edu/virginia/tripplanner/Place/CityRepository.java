package edu.virginia.tripplanner.Place;

import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
@Repository
public class CityRepository {

    private final JdbcTemplate jdbc;

    public CityRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }
    private static final RowMapper<CityDTO> CITY_MAPPER = (rs, rowNum) -> new CityDTO(
            rs.getInt("city_id"),
            rs.getString("city_name"),
            rs.getString("region"),
            rs.getString("country"));

    public List<CityDTO> findAll() {
        String sql = """
                SELECT city_id, city_name, region, country
                FROM City
                ORDER BY country, city_name
                """;
        return jdbc.query(sql, CITY_MAPPER);
    }
}
