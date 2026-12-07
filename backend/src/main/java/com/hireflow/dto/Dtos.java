package com.hireflow.dto;

import com.hireflow.model.ApplicationStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

/**
 * Request / response objects. We never expose entities directly, so the
 * password hash and internal fields cannot leak through the API.
 */
public final class Dtos {

    private Dtos() {
    }

    public record RegisterRequest(
            @NotBlank String name,
            @NotBlank @Email String email,
            @NotBlank @Size(min = 6, message = "Password must be at least 6 characters") String password) {
    }

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password) {
    }

    public record AuthResponse(String token, String name, String email, String role) {
    }

    public record JobRequest(
            @NotBlank String title,
            @NotBlank @Size(max = 4000) String description,
            String location,
            @NotEmpty(message = "Add at least one required skill") List<String> requiredSkills) {
    }

    public record JobResponse(
            Long id,
            String title,
            String description,
            String location,
            List<String> requiredSkills,
            String status,
            String postedBy,
            Instant createdAt) {
    }

    public record ApplicationResponse(
            Long id,
            Long jobId,
            String jobTitle,
            String candidateName,
            String candidateEmail,
            int matchScore,
            List<String> matchedSkills,
            List<String> missingSkills,
            String status,
            Instant appliedAt,
            String resumeFileName) {
    }

    public record StatusUpdateRequest(@NotNull ApplicationStatus status) {
    }
}
