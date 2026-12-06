package edu.virginia.tripplanner.Profile;

import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import edu.virginia.tripplanner.auth.AppUserPrincipal;
import edu.virginia.tripplanner.Profile.dto.ProfileResponse;
import edu.virginia.tripplanner.Profile.dto.ProfileUpdateRequest;

@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final ProfileService profileService;

    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping
    public ProfileResponse get(@AuthenticationPrincipal AppUserPrincipal me) {
        return profileService.get(me.getUserId());
    }

    @PutMapping
    public ProfileResponse update(@Valid @RequestBody ProfileUpdateRequest body,@AuthenticationPrincipal AppUserPrincipal me) {
        return profileService.update(me.getUserId(), body);
    }
}
