package edu.virginia.tripplanner.auth;

import edu.virginia.tripplanner.auth.dto.RegisterRequest;
import edu.virginia.tripplanner.auth.dto.UserResponse;
import edu.virginia.tripplanner.common.ApiException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class AuthService {

    private static final String EMAIL_TAKEN = "An account with that email already exists";

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    public UserResponse register(RegisterRequest req) {
        String email = normalizeEmail(req.email());

        if (users.emailExists(email)) {
            throw new ApiException(HttpStatus.CONFLICT, EMAIL_TAKEN);
        }

        String hash = passwordEncoder.encode(req.password());   
        int userId;
        try {
            userId = users.insert(req.firstName().trim(), req.lastName().trim(), email, hash);
        } catch (DuplicateKeyException e) {
            throw new ApiException(HttpStatus.CONFLICT, EMAIL_TAKEN);
        }
        return getUser(userId);
    }

    public UserResponse getUser(int userId) {
        return users.findPublicById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
    }

    public static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}