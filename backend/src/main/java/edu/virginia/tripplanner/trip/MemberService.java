package edu.virginia.tripplanner.trip;

import java.util.List;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import edu.virginia.tripplanner.auth.AuthService;
import edu.virginia.tripplanner.common.ApiException;
import edu.virginia.tripplanner.common.TripAccess;
import edu.virginia.tripplanner.trip.dto.InviteRequest;
import edu.virginia.tripplanner.trip.dto.MemberResponse;

@Service
public class MemberService {

    private final MemberRepository members;
    private final TripAccess tripAccess;

    public MemberService(MemberRepository members, TripAccess tripAccess) {
        this.members = members;
        this.tripAccess = tripAccess;
    }

    public List<MemberResponse> listMembers(int tripId, int userId) {
        tripAccess.requireMember(tripId, userId);      
        return members.findMembers(tripId);
    }

    @Transactional
    public MemberResponse invite(int tripId, InviteRequest req, int userId) {
        tripAccess.requireOwner(tripId, userId);        
        String email = AuthService.normalizeEmail(req.email());
        int newUserId = members.findUserIdByEmail(email).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "No account with that email"));
        if (members.findMember(tripId, newUserId).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "That person is already on this trip");
        }
        try {
            members.addMember(tripId, newUserId);
        } catch (DuplicateKeyException e) {             
            throw new ApiException(HttpStatus.CONFLICT, "That person is already on this trip");
        }
        return members.findMember(tripId, newUserId).orElseThrow();
    }

    @Transactional
    public void remove(int tripId, int targetUserId, int userId) {
        tripAccess.requireOwner(tripId, userId);         

        MemberResponse target = members.findMember(tripId, targetUserId).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Member not found"));
        if ("owner".equals(target.role())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "The trip owner can't be removed");
        }
        if (members.hasExpensesOnTrip(tripId, targetUserId)) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "This member has expenses or shares on this trip and can't be removed");
        }
        members.removeMember(tripId, targetUserId);
    }
}
