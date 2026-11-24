package com.ort14.supportdesk.user;

import java.time.Instant;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * DTOs de entrada y salida del módulo de usuarios.
 */
public final class UserDtos {

    private UserDtos() {
    }

    public record RegisterRequest(
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(max = 100) String fullName,
            @NotBlank @Size(min = 8, max = 72) String password) {
    }

    public record CreateUserRequest(
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(max = 100) String fullName,
            @NotBlank @Size(min = 8, max = 72) String password,
            @NotNull Role role) {
    }

    public record UpdateUserStatusRequest(@NotNull Boolean active) {
    }

    public record UserResponse(
            Long id,
            String email,
            String fullName,
            Role role,
            boolean active,
            Instant createdAt) {

        public static UserResponse from(User user) {
            return new UserResponse(user.getId(), user.getEmail(), user.getFullName(),
                    user.getRole(), user.isActive(), user.getCreatedAt());
        }
    }

    /** Vista reducida de un usuario para incrustar en otras respuestas. */
    public record UserSummary(Long id, String fullName, String email) {

        public static UserSummary from(User user) {
            return user == null ? null : new UserSummary(user.getId(), user.getFullName(), user.getEmail());
        }
    }
}
