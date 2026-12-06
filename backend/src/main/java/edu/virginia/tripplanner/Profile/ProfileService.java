package edu.virginia.tripplanner.Profile;

import java.util.LinkedHashSet;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import edu.virginia.tripplanner.common.ApiException;
import edu.virginia.tripplanner.Profile.ProfileRepository.UserRow;
import edu.virginia.tripplanner.Profile.dto.ProfileResponse;
import edu.virginia.tripplanner.Profile.dto.ProfileUpdateRequest;

@Service
public class ProfileService {

    private final ProfileRepository profiles;

    public ProfileService(ProfileRepository profiles) {
        this.profiles = profiles;
    }

    public ProfileResponse get(int me) {
        UserRow u = profiles.findUser(me)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
        return new ProfileResponse(u.userId(), u.firstName(), u.lastName(), u.email(), profiles.findPhones(me));
    }

    @Transactional
    public ProfileResponse update(int me, ProfileUpdateRequest req) {
        List<String> phones = req.phoneNumbers() == null ? null : cleanPhones(req.phoneNumbers());

        if (phones != null) {
            List<String> taken = profiles.findPhonesOwnedByOthers(phones, me);
            if (!taken.isEmpty()) {
                throw new ApiException(HttpStatus.CONFLICT,
                        "Phone number " + taken.get(0) + " is already used by another account");
            }
        }

        profiles.updateName(me, req.firstName(), req.lastName());
        if (phones != null) {
            profiles.deletePhones(me);        
            if (!phones.isEmpty()) {
                profiles.insertPhones(me, phones);
            }
        }
        return get(me);
    }

    
    private List<String> cleanPhones(List<String> raw) {
        LinkedHashSet<String> out = new LinkedHashSet<>();
        for (String p : raw) {
            if (p == null || p.isBlank()) continue;
            String phone = p.trim();
            if (phone.length() > 20) {
                throw bad("Phone number " + phone + " is longer than 20 characters");
            }
            if (!phone.matches("[0-9+()\\-. ]+")) {
                throw bad("Phone number " + phone + " can only contain digits, spaces, +, -, . and parentheses");
            }
            int digits = phone.replaceAll("\\D", "").length();
            if (digits < 10 || digits > 15) {
                throw bad("Phone number " + phone + " must have 10 to 15 digits");
            }
            out.add(phone);
        }
        return List.copyOf(out);
    }

    private static ApiException bad(String msg) {
        return new ApiException(HttpStatus.BAD_REQUEST, msg);
    }
}
