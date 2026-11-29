package edu.virginia.tripplanner.trip.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record InviteRequest(
    @NotBlank @Email(regexp = ".+@.+\\..+", message = "must be a valid email") String email
) {
    public InviteRequest {
        email = email == null ? null : email.trim();
    }
}
