package edu.virginia.tripplanner.expense;

import edu.virginia.tripplanner.common.ApiException;
import edu.virginia.tripplanner.common.TripAccess;
import edu.virginia.tripplanner.expense.ExpenseRepository.ExpensePermission;
import edu.virginia.tripplanner.expense.ExpenseRepository.ExpenseRow;
import edu.virginia.tripplanner.expense.ExpenseRepository.ShareRow;
import edu.virginia.tripplanner.expense.dto.ExpenseRequest;
import edu.virginia.tripplanner.expense.dto.ExpenseResponse;
import edu.virginia.tripplanner.expense.dto.ExpenseResponse.PersonRef;
import edu.virginia.tripplanner.expense.dto.ExpenseResponse.PlaceRef;
import edu.virginia.tripplanner.expense.dto.ExpenseResponse.ShareResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class ExpenseService {

    private final ExpenseRepository expenses;
    private final TripAccess tripAccess;

    public ExpenseService(ExpenseRepository expenses, TripAccess tripAccess) {
        this.expenses = expenses;
        this.tripAccess = tripAccess;
    }

    
    //viewing
    @Transactional(readOnly = true)
    public List<ExpenseResponse> list(int tripId, int me) {
        String role = tripAccess.requireMember(tripId, me);         

        //every share in the trip, grouped by expense id
        Map<Integer, List<ShareResponse>> sharesByExpense = new HashMap<>();
        for (ShareRow share : expenses.findSharesByTrip(tripId)) {
            sharesByExpense.computeIfAbsent(share.expenseId(), id -> new ArrayList<>()).add(toShare(share));
        }

        //the expenses, each matched with its shares
        return expenses.findByTrip(tripId).stream()
                .map(row -> toResponse(row, sharesByExpense.getOrDefault(row.expenseId(), List.of()), role, me))
                .toList();
    }

    @Transactional(readOnly = true)
    public ExpenseResponse get(int tripId, int expenseId, int me) {
        String role = tripAccess.requireMember(tripId, me);
        return load(tripId, expenseId, role, me);
    }


    //adding
    @Transactional
    public ExpenseResponse create(int tripId, ExpenseRequest req, int me) {
        String role = tripAccess.requireMember(tripId, me);
        requireAllMembers(tripId, req.splitUserIds(), "Everyone in the split must be a member of this trip");

        int expenseId = expenses.insertExpense(tripId, me, req);
        expenses.insertShares(expenseId, SplitCalculator.equalSplit(req.amount(), req.splitUserIds()));
        if (req.placeId() != null) {
            expenses.insertCharge(expenseId, req.placeId());
        }
        return load(tripId, expenseId, role, me);
    }


    //editing
    @Transactional
    public ExpenseResponse update(int tripId, int expenseId, ExpenseRequest req, int me) {
        ExpensePermission perm = requireCanChange(tripId, expenseId, me);

        int payerId = perm.payerId();
        Integer requestedPayer = req.payerUserId();
        if (requestedPayer != null && !requestedPayer.equals(payerId)) {
            if (!perm.isOwner()) {
                throw new ApiException(HttpStatus.FORBIDDEN, "Only the trip owner can change who paid");
            }
            requireAllMembers(tripId, List.of(requestedPayer), "The new payer must be a member of this trip");
            payerId = requestedPayer;
        }
        requireAllMembers(tripId, req.splitUserIds(), "Everyone in the split must be a member of this trip");

        try {
            expenses.setAppUserId(me);                                    
            expenses.updateExpense(expenseId, req, payerId);
            expenses.deleteShares(expenseId);                             
            expenses.insertShares(expenseId, SplitCalculator.equalSplit(req.amount(), req.splitUserIds()));
            expenses.deleteCharge(expenseId);                          
            if (req.placeId() != null) {
                expenses.insertCharge(expenseId, req.placeId());
            }
        } finally {
            expenses.setAppUserId(null);                                  
        }
        return load(tripId, expenseId, perm.role(), me);
    }

    
    //deleting
    @Transactional
    public void delete(int tripId, int expenseId, int me) {
        requireCanChange(tripId, expenseId, me);
        try {
            expenses.setAppUserId(me);
            expenses.deleteExpense(expenseId);                            
        } finally {
            expenses.setAppUserId(null);
        }
    }


    //helpers
    private ExpensePermission requireCanChange(int tripId, int expenseId, int me) {
        ExpensePermission perm = expenses.findPermission(tripId, expenseId, me)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Expense not found"));
        if (!perm.isOwner() && perm.payerId() != me) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only change expenses you paid");
        }
        return perm;
    }

    private void requireAllMembers(int tripId, List<Integer> userIds, String message) {
        Set<Integer> distinct = new HashSet<>(userIds);
        if (expenses.countMembers(tripId, distinct) != distinct.size()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, message);
        }
    }
    
    private ExpenseResponse load(int tripId, int expenseId, String role, int me) {
        ExpenseRow row = expenses.findOne(tripId, expenseId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Expense not found"));
        List<ShareResponse> shares = expenses.findSharesByExpense(expenseId).stream()
                .map(this::toShare)
                .toList();
        return toResponse(row, shares, role, me);
    }

    private ExpenseResponse toResponse(ExpenseRow r, List<ShareResponse> shares, String role, int me) {
        PlaceRef place = r.placeId() == null ? null : new PlaceRef(r.placeId(), r.placeName());
        boolean canEdit = "owner".equals(role) || r.payerId() == me;
        return new ExpenseResponse(
                r.expenseId(), r.description(), r.amount(), r.expenseDate(),
                r.category(), r.location(),
                new PersonRef(r.payerId(), r.payerFirstName(), r.payerLastName()),
                place, shares, canEdit);
    }

    private ShareResponse toShare(ShareRow s) {
        return new ShareResponse(s.userId(), s.firstName(), s.lastName(), s.shareAmount());
    }
}