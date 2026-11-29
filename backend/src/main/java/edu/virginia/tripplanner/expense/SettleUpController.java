package edu.virginia.tripplanner.expense;

import edu.virginia.tripplanner.auth.AppUserPrincipal;
import edu.virginia.tripplanner.expense.dto.SettleUpResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SettleUpController {

    private final SettleUpService settleUpService;

    public SettleUpController(SettleUpService settleUpService) {
        this.settleUpService = settleUpService;
    }

    @GetMapping("/api/trips/{tripId}/settle-up")
    public SettleUpResponse settleUp(@PathVariable("tripId") int tripId,
                                     @AuthenticationPrincipal AppUserPrincipal me) {
        return settleUpService.settleUp(tripId, me.getUserId());
    }
}