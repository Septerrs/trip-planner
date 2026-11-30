package edu.virginia.tripplanner.expense.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ExpenseRequest(
        @Size(max = 255) String description,                                   
        @NotNull @DecimalMin("0.01") @Digits(integer = 8, fraction = 2)
        BigDecimal amount,                                                     
        @NotNull LocalDate expenseDate,                                       
        @Pattern(regexp = "food|lodging|transport|activities|shopping|other",
                 message = "must be one of: food, lodging, transport, activities, shopping, other")
        String category,                                                       
        @Size(max = 150) String location,                                     
        Integer placeId,                                                       
        @NotEmpty List<@NotNull Integer> splitUserIds,                         
        Integer payerUserId                                                 
) {

    public ExpenseRequest {
        description = clean(description);
        category = clean(category);
        location = clean(location);
    }

    private static String clean(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;    
    }
}