package edu.virginia.tripplanner.auth.dto;

public record UserResponse(int userId, String firstName, String lastName, String email) {}