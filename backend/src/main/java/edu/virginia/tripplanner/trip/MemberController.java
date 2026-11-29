package edu.virginia.tripplanner.trip;
import java.util.List;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import edu.virginia.tripplanner.auth.AppUserPrincipal;
import edu.virginia.tripplanner.trip.dto.InviteRequest;
import edu.virginia.tripplanner.trip.dto.MemberResponse;

@RestController
@RequestMapping("/api/trips/{tripId}/members")
public class MemberController {

    private final MemberService memberService;

    public MemberController(MemberService memberService) {
        this.memberService = memberService;
    }
    @GetMapping
    public List<MemberResponse> list(@PathVariable int tripId,
                                     @AuthenticationPrincipal AppUserPrincipal me) {
        return memberService.listMembers(tripId, me.getUserId());
    }
    @PostMapping
    public ResponseEntity<MemberResponse> invite(@PathVariable int tripId,
                                                 @Valid @RequestBody InviteRequest body,
                                                 @AuthenticationPrincipal AppUserPrincipal me) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(memberService.invite(tripId, body, me.getUserId()));
    }
    @DeleteMapping("/{userId}")
    public ResponseEntity<Void> remove(@PathVariable int tripId,
                                       @PathVariable int userId,
                                       @AuthenticationPrincipal AppUserPrincipal me) {
        memberService.remove(tripId, userId, me.getUserId());
        return ResponseEntity.noContent().build();
    }
}
