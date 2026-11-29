package edu.virginia.tripplanner.expense.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ExpenseResponse(
        int expenseId,
        String description,
        BigDecimal amount,
        LocalDate expenseDate,
        String category,
        String location,
        PersonRef payer,
        PlaceRef place,                 
        List<ShareResponse> shares,
        boolean canEdit                 
) {
    public record PersonRef(int userId, String firstName, String lastName) {}
    public record PlaceRef(int placeId, String name) {}
    public record ShareResponse(int userId, String firstName, String lastName, BigDecimal shareAmount) {}
}