package edu.virginia.tripplanner.expense;

import edu.virginia.tripplanner.expense.dto.ExpenseRequest;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class ExpenseRepository {

    private final NamedParameterJdbcTemplate jdbc;

    public ExpenseRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }


    //row types
    public record ExpenseRow(int expenseId, String description, BigDecimal amount, LocalDate expenseDate,
                             String category, String location,
                             int payerId, String payerFirstName, String payerLastName,
                             Integer placeId, String placeName) {}

    public record ShareRow(int expenseId, int userId, String firstName, String lastName,
                           BigDecimal shareAmount) {}

    public record ExpensePermission(int payerId, String role) {
        public boolean isOwner() {
            return "owner".equals(role);
        }
    }

    public record BalanceRow(int userId, String firstName, String lastName,
                            BigDecimal paid, BigDecimal owed) {}


    //reading expenses
    private static final String SELECT_EXPENSE = """
            SELECT e.expense_id, e.description, e.amount, e.expense_date,
                   e.expense_category, e.expense_location,
                   e.user_id AS payer_id, u.first_name AS payer_first_name, u.last_name AS payer_last_name,
                   c.place_id, p.name AS place_name
            FROM Expense e
            JOIN User_public u  ON u.user_id = e.user_id
            LEFT JOIN Charges c ON c.expense_id = e.expense_id
            LEFT JOIN Place p   ON p.place_id = c.place_id
            """;

    public List<ExpenseRow> findByTrip(int tripId) {
        String sql = SELECT_EXPENSE + """
                WHERE e.trip_id = :tripId
                ORDER BY e.expense_date DESC, e.expense_id DESC
                """;
        return jdbc.query(sql, new MapSqlParameterSource("tripId", tripId), this::mapExpense);
    }

    public Optional<ExpenseRow> findOne(int tripId, int expenseId) {
        String sql = SELECT_EXPENSE + "WHERE e.trip_id = :tripId AND e.expense_id = :expenseId";
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("tripId", tripId)
                .addValue("expenseId", expenseId);
        return jdbc.query(sql, params, this::mapExpense).stream().findFirst();
    }


    //reading shares
    public List<ShareRow> findSharesByTrip(int tripId) {
        String sql = """
                SELECT s.expense_id, s.user_id, u.first_name, u.last_name, s.share_amount
                FROM Shares s
                JOIN Expense e     ON e.expense_id = s.expense_id
                JOIN User_public u ON u.user_id = s.user_id
                WHERE e.trip_id = :tripId
                ORDER BY s.expense_id, s.user_id
                """;
        return jdbc.query(sql, new MapSqlParameterSource("tripId", tripId), this::mapShare);
    }

    public List<ShareRow> findSharesByExpense(int expenseId) {
        String sql = """
                SELECT s.expense_id, s.user_id, u.first_name, u.last_name, s.share_amount
                FROM Shares s
                JOIN User_public u ON u.user_id = s.user_id
                WHERE s.expense_id = :expenseId
                ORDER BY s.user_id
                """;
        return jdbc.query(sql, new MapSqlParameterSource("expenseId", expenseId), this::mapShare);
    }

    
    //permission checks
    public Optional<ExpensePermission> findPermission(int tripId, int expenseId, int userId) {
        String sql = """
                SELECT e.user_id AS payer_id, j.role
                FROM Expense e
                JOIN Joins j ON j.trip_id = e.trip_id AND j.user_id = :userId
                WHERE e.expense_id = :expenseId AND e.trip_id = :tripId
                """;
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("tripId", tripId)
                .addValue("expenseId", expenseId)
                .addValue("userId", userId);
        return jdbc.query(sql, params,
                (rs, i) -> new ExpensePermission(rs.getInt("payer_id"), rs.getString("role")))
                .stream().findFirst();
    }

    public int countMembers(int tripId, Collection<Integer> userIds) {
        String sql = "SELECT COUNT(*) FROM Joins WHERE trip_id = :tripId AND user_id IN (:userIds)";
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("tripId", tripId)
                .addValue("userIds", userIds);        
        Integer count = jdbc.queryForObject(sql, params, Integer.class);
        return count == null ? 0 : count;
    }

    public List<BalanceRow> findBalances(int tripId) {
        String sql = """
                SELECT u.user_id, u.first_name, u.last_name,
                       COALESCE((SELECT SUM(e.amount)
                                 FROM Expense e
                                 WHERE e.trip_id = :tripId AND e.user_id = u.user_id), 0) AS paid,
                       COALESCE((SELECT SUM(s.share_amount)
                                 FROM Shares s
                                 JOIN Expense e ON e.expense_id = s.expense_id
                                 WHERE e.trip_id = :tripId AND s.user_id = u.user_id), 0) AS owed
                FROM Joins j
                JOIN User_public u ON u.user_id = j.user_id
                WHERE j.trip_id = :tripId
                ORDER BY u.first_name, u.last_name
                """;
        return jdbc.query(sql, new MapSqlParameterSource("tripId", tripId),
                (rs, i) -> new BalanceRow(
                        rs.getInt("user_id"),
                        rs.getString("first_name"),
                        rs.getString("last_name"),
                        rs.getBigDecimal("paid"),
                        rs.getBigDecimal("owed")));
    }

    
    //writing checks
    public int insertExpense(int tripId, int payerId, ExpenseRequest req) {
        String sql = """
                INSERT INTO Expense (description, amount, expense_date, expense_category,
                                     expense_location, user_id, trip_id)
                VALUES (:description, :amount, :expenseDate, :category, :location, :payerId, :tripId)
                """;
        MapSqlParameterSource params = expenseParams(req, payerId).addValue("tripId", tripId);
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(sql, params, keyHolder, new String[] {"expense_id"});
        return keyHolder.getKey().intValue();
    }

    public void updateExpense(int expenseId, ExpenseRequest req, int payerId) {
        String sql = """
                UPDATE Expense
                SET description = :description, amount = :amount, expense_date = :expenseDate,
                    expense_category = :category, expense_location = :location, user_id = :payerId
                WHERE expense_id = :expenseId
                """;
        jdbc.update(sql, expenseParams(req, payerId).addValue("expenseId", expenseId));
    }

    public void deleteExpense(int expenseId) {
        jdbc.update("DELETE FROM Expense WHERE expense_id = :expenseId",
                new MapSqlParameterSource("expenseId", expenseId));
    }

    public void insertShares(int expenseId, Map<Integer, BigDecimal> shares) {
        String sql = "INSERT INTO Shares (user_id, expense_id, share_amount) VALUES (:userId, :expenseId, :shareAmount)";
        SqlParameterSource[] batch = shares.entrySet().stream()
                .map(entry -> new MapSqlParameterSource()
                        .addValue("userId", entry.getKey())
                        .addValue("expenseId", expenseId)
                        .addValue("shareAmount", entry.getValue()))
                .toArray(SqlParameterSource[]::new);
        jdbc.batchUpdate(sql, batch);       
    }

    public void deleteShares(int expenseId) {
        jdbc.update("DELETE FROM Shares WHERE expense_id = :expenseId",
                new MapSqlParameterSource("expenseId", expenseId));
    }

    public void insertCharge(int expenseId, int placeId) {
        jdbc.update("INSERT INTO Charges (expense_id, place_id) VALUES (:expenseId, :placeId)",
                new MapSqlParameterSource().addValue("expenseId", expenseId).addValue("placeId", placeId));
    }

    public void deleteCharge(int expenseId) {
        jdbc.update("DELETE FROM Charges WHERE expense_id = :expenseId",
                new MapSqlParameterSource("expenseId", expenseId));
    }

    public void setAppUserId(Integer userId) {
        jdbc.update("SET @app_user_id = :userId", new MapSqlParameterSource("userId", userId));
    }

    
    //helpers
    private MapSqlParameterSource expenseParams(ExpenseRequest req, int payerId) {
        return new MapSqlParameterSource()
                .addValue("description", req.description())
                .addValue("amount", req.amount())
                .addValue("expenseDate", Date.valueOf(req.expenseDate()))
                .addValue("category", req.category())
                .addValue("location", req.location())
                .addValue("payerId", payerId);
    }

    private ExpenseRow mapExpense(ResultSet rs, int rowNum) throws SQLException {
        return new ExpenseRow(
                rs.getInt("expense_id"),
                rs.getString("description"),
                rs.getBigDecimal("amount"),
                rs.getObject("expense_date", LocalDate.class),
                rs.getString("expense_category"),
                rs.getString("expense_location"),
                rs.getInt("payer_id"),
                rs.getString("payer_first_name"),
                rs.getString("payer_last_name"),
                rs.getObject("place_id", Integer.class),    
                rs.getString("place_name"));
    }

    private ShareRow mapShare(ResultSet rs, int rowNum) throws SQLException {
        return new ShareRow(
                rs.getInt("expense_id"),
                rs.getInt("user_id"),
                rs.getString("first_name"),
                rs.getString("last_name"),
                rs.getBigDecimal("share_amount"));
    }
}