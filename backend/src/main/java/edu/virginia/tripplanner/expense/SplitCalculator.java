package edu.virginia.tripplanner.expense;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class SplitCalculator {

    private SplitCalculator() {}  

    public static Map<Integer, BigDecimal> equalSplit(BigDecimal amount, List<Integer> userIds) {
        List<Integer> ids = userIds.stream().distinct().sorted().toList();
        if (ids.isEmpty()) {
            throw new IllegalArgumentException("Split needs at least one person");
        }
        long totalCents = amount.movePointRight(2).longValueExact();   
        long base = totalCents / ids.size();                          
        long extra = totalCents % ids.size();  

        Map<Integer, BigDecimal> shares = new LinkedHashMap<>();
        for (int i = 0; i < ids.size(); i++) {
            long cents = base + (i < extra ? 1 : 0);                    
            shares.put(ids.get(i), BigDecimal.valueOf(cents, 2));      
        }
        return shares;
    }
}