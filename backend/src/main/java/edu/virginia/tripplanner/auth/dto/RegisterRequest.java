package edu.virginia.tripplanner.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank @Size(max = 50) String firstName,
        @NotBlank @Size(max = 50) String lastName,
        @NotBlank @Size(max = 100)
        @Email(regexp = ".+@.+\\..+", message = "must be a valid email")
        String email,
        @NotBlank @Size(min = 8, max = 72) String password
) {
    public RegisterRequest {
        firstName = firstName == null ? null : firstName.trim();
        lastName  = lastName  == null ? null : lastName.trim();
        email     = email     == null ? null : email.trim();
    }
}

