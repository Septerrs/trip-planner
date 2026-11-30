package edu.virginia.tripplanner.expense.dto;

import java.math.BigDecimal;

public record TransferResponse(
        int fromUserId,
        String fromName,    
        int toUserId,
        String toName,      
        BigDecimal amount
) {}