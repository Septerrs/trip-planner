package edu.virginia.tripplanner.expense.dto;

import java.util.List;

public record SettleUpResponse(
        List<BalanceResponse> balances,     
        List<TransferResponse> transfers    
) {}