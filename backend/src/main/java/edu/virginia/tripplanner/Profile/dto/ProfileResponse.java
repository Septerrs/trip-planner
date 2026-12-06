package edu.virginia.tripplanner.Profile.dto;

import java.util.List;

public record ProfileResponse(int userId, String firstName, String lastName,String email, List<String> phoneNumbers) {}
