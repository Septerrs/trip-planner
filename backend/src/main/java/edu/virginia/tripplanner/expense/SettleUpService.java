package edu.virginia.tripplanner.expense;

import edu.virginia.tripplanner.common.TripAccess;
import edu.virginia.tripplanner.expense.dto.BalanceResponse;
import edu.virginia.tripplanner.expense.dto.SettleUpResponse;
import edu.virginia.tripplanner.expense.dto.TransferResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

@Service
public class SettleUpService {

    private final ExpenseRepository expenses;
    private final TripAccess tripAccess;

    public SettleUpService(ExpenseRepository expenses, TripAccess tripAccess) {
        this.expenses = expenses;
        this.tripAccess = tripAccess;
    }

    @Transactional(readOnly = true)
    public SettleUpResponse settleUp(int tripId, int me) {
        tripAccess.requireMember(tripId, me);                      

        List<BalanceResponse> balances = expenses.findBalances(tripId).stream()
                .map(row -> new BalanceResponse(
                        row.userId(), row.firstName(), row.lastName(),
                        money(row.paid()),
                        money(row.owed()),
                        money(row.paid().subtract(row.owed()))))
                .toList();

        return new SettleUpResponse(balances, matchTransfers(balances));
    }

    static List<TransferResponse> matchTransfers(List<BalanceResponse> balances) {
        Comparator<Person> biggestFirst = Comparator
                .comparing((Person p) -> p.amount).reversed()
                .thenComparingInt(p -> p.userId);               

        PriorityQueue<Person> creditors = new PriorityQueue<>(biggestFirst);  
        PriorityQueue<Person> debtors = new PriorityQueue<>(biggestFirst);     

        for (BalanceResponse b : balances) {
            String name = b.firstName() + " " + b.lastName();
            if (b.net().signum() > 0) {
                creditors.add(new Person(b.userId(), name, b.net()));
            } else if (b.net().signum() < 0) {
                debtors.add(new Person(b.userId(), name, b.net().negate()));
            }
            
        }

        List<TransferResponse> transfers = new ArrayList<>();
        while (!creditors.isEmpty() && !debtors.isEmpty()) {
            Person debtor = debtors.poll();                        
            Person creditor = creditors.poll();                  
            BigDecimal pay = debtor.amount.min(creditor.amount);    

            transfers.add(new TransferResponse(debtor.userId, debtor.name,
                                               creditor.userId, creditor.name, pay));

            debtor.amount = debtor.amount.subtract(pay);
            creditor.amount = creditor.amount.subtract(pay);
            if (debtor.amount.signum() > 0) debtors.add(debtor);         
            if (creditor.amount.signum() > 0) creditors.add(creditor);   
        }
        return transfers;
    }

    private static BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private static final class Person {
        final int userId;
        final String name;
        BigDecimal amount;                                         

        Person(int userId, String name, BigDecimal amount) {
            this.userId = userId;
            this.name = name;
            this.amount = amount;
        }
    }
}