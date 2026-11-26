package edu.virginia.tripplanner.common;

import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class HealthController {

    private final JdbcTemplate jdbc;

    public HealthController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        String database = jdbc.queryForObject("SELECT DATABASE()", String.class);
        String dbUser = jdbc.queryForObject("SELECT CURRENT_USER()", String.class);
        return Map.of("status", "ok", "database", database, "dbUser", dbUser);
    }
}
