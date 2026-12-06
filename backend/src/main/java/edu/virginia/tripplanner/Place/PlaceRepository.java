package edu.virginia.tripplanner.Place;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class PlaceRepository {

    private final NamedParameterJdbcTemplate jdbc;

    public PlaceRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    static final Map<String, String> ORDER_BY = Map.of(
            "rating", "p.rating IS NULL, p.rating DESC, p.name",
            "price",  "p.price_range IS NULL, LENGTH(p.price_range), p.name",
            "name",   "p.name");

    private static final String BASE_SELECT = """
            SELECT p.place_id, p.name, p.description, p.place_type, p.price_range, p.rating,
                   p.street, p.postal_code, c.city_id, c.city_name, c.country,
                   (SELECT GROUP_CONCAT(cat.category_type ORDER BY cat.category_type SEPARATOR '|')
                    FROM Classifies cl
                    JOIN Category cat ON cat.category_id = cl.category_id
                    WHERE cl.place_id = p.place_id) AS categories
            FROM Place p
            JOIN City c ON c.city_id = p.city_id
            WHERE 1 = 1
            """;

    private static final RowMapper<PlaceResponse> PLACE_MAPPER = (rs, rowNum) -> {
        String cats = rs.getString("categories");
        return new PlaceResponse(
                rs.getInt("place_id"),
                rs.getString("name"),
                rs.getString("description"),
                rs.getString("place_type"),
                rs.getString("price_range"),
                rs.getBigDecimal("rating"),
                rs.getString("street"),
                rs.getString("postal_code"),
                rs.getInt("city_id"),
                rs.getString("city_name"),
                rs.getString("country"),
                cats == null ? List.of() : Arrays.asList(cats.split("\\|")));
    };

    public List<PlaceResponse> search(PlaceSearch s) {
        StringBuilder sql = new StringBuilder(BASE_SELECT);
        MapSqlParameterSource params = new MapSqlParameterSource();

        if (s.cityId() != null) {
            sql.append(" AND p.city_id = :cityId");
            params.addValue("cityId", s.cityId());
        }
        if (s.type() != null) {
            sql.append(" AND p.place_type = :type");
            params.addValue("type", s.type());
        }
        if (s.minRating() != null) {
            sql.append(" AND p.rating >= :minRating");
            params.addValue("minRating", s.minRating());
        }
        if (s.maxPrice() != null) {                        
            sql.append(" AND p.price_range IS NOT NULL AND LENGTH(p.price_range) <= :maxPriceLen");
            params.addValue("maxPriceLen", s.maxPrice().length());
        }
        if (s.categoryId() != null) {
            sql.append(" AND EXISTS (SELECT 1 FROM Classifies cl2"
                    + " WHERE cl2.place_id = p.place_id AND cl2.category_id = :categoryId)");
            params.addValue("categoryId", s.categoryId());
        }
        if (s.q() != null) {
            sql.append(" AND p.name LIKE CONCAT('%', :q, '%')");
            params.addValue("q", s.q());
        }

        sql.append(" ORDER BY ").append(ORDER_BY.get(s.sort())).append(" LIMIT 200");
        return jdbc.query(sql.toString(), params, PLACE_MAPPER);
    }

    public List<CategoryResponse> findCategories() {
        return jdbc.query("SELECT category_id, category_type FROM Category ORDER BY category_type",
                (rs, rowNum) -> new CategoryResponse(rs.getInt("category_id"), rs.getString("category_type")));
    }
}