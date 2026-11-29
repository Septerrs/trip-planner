package edu.virginia.tripplanner.expense.dto;

import java.math.BigDecimal;

public record BalanceResponse(
        int userId,
        String firstName,
        String lastName,
        BigDecimal paid,      
        BigDecimal owed,     
        BigDecimal net       
) {}