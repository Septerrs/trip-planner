package edu.virginia.tripplanner.expense;

import edu.virginia.tripplanner.auth.AppUserPrincipal;
import edu.virginia.tripplanner.expense.dto.ExpenseRequest;
import edu.virginia.tripplanner.expense.dto.ExpenseResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/trips/{tripId}/expenses")
public class ExpenseController {

    private final ExpenseService expenseService;

    public ExpenseController(ExpenseService expenseService) {
        this.expenseService = expenseService;
    }

    @GetMapping
    public List<ExpenseResponse> list(@PathVariable("tripId") int tripId,
                                      @AuthenticationPrincipal AppUserPrincipal me) {
        return expenseService.list(tripId, me.getUserId());
    }

    @GetMapping("/{expenseId}")
    public ExpenseResponse get(@PathVariable("tripId") int tripId,
                               @PathVariable("expenseId") int expenseId,
                               @AuthenticationPrincipal AppUserPrincipal me) {
        return expenseService.get(tripId, expenseId, me.getUserId());
    }

    @PostMapping
    public ResponseEntity<ExpenseResponse> create(@PathVariable("tripId") int tripId,
                                                  @Valid @RequestBody ExpenseRequest body,
                                                  @AuthenticationPrincipal AppUserPrincipal me) {
        ExpenseResponse created = expenseService.create(tripId, body, me.getUserId());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{expenseId}")
    public ExpenseResponse update(@PathVariable("tripId") int tripId,
                                  @PathVariable("expenseId") int expenseId,
                                  @Valid @RequestBody ExpenseRequest body,
                                  @AuthenticationPrincipal AppUserPrincipal me) {
        return expenseService.update(tripId, expenseId, body, me.getUserId());
    }

    @DeleteMapping("/{expenseId}")
    public ResponseEntity<Void> delete(@PathVariable("tripId") int tripId,
                                       @PathVariable("expenseId") int expenseId,
                                       @AuthenticationPrincipal AppUserPrincipal me) {
        expenseService.delete(tripId, expenseId, me.getUserId());
        return ResponseEntity.noContent().build();
    }
}