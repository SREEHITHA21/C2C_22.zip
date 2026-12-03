package com.university.timetable.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public class AuthDtos {
    public record LoginRequest(@NotBlank String username, @NotBlank String password) {}

    public record RegisterRequest(
            @NotBlank String username,
            @NotBlank @Email String email,
            @NotBlank String password,
            @NotBlank String fullName,
            @NotBlank String role,
            Long departmentId,
            String codeOrRoll,
            String designation,
            Integer semester
    ) {}

    public record AuthResponse(
            String token,
            Long userId,
            String username,
            String fullName,
            String email,
            String role,
            Long profileId
    ) {}
}
