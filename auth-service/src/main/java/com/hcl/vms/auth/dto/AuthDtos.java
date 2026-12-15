package com.hcl.vms.auth.dto;

import com.hcl.vms.core.constant.Constants;
import com.hcl.vms.core.enums.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record RegisterRequest(
            @NotBlank(message = "fullName is required")
            @Size(max = Constants.MAX_NAME_LENGTH)
            String fullName,

            @NotBlank(message = "email is required")
            @Email(message = "email must be valid")
            @Size(max = Constants.MAX_EMAIL_LENGTH)
            String email,

            @NotBlank(message = "password is required")
            @Size(min = 8, max = 72, message = "password must be 8 to 72 characters")
            String password,

            @NotBlank(message = "phone is required")
            @Pattern(regexp = Constants.PHONE_REGEX, message = "phone must contain 10 to 15 digits")
            String phone) {
    }

    public record LoginRequest(
            @NotBlank(message = "email is required")
            @Email(message = "email must be valid")
            String email,

            @NotBlank(message = "password is required")
            String password) {
    }

    public record RefreshTokenRequest(
            @NotBlank(message = "refreshToken is required")
            String refreshToken) {
    }

    public record CreateStaffUserRequest(
            @NotBlank(message = "fullName is required")
            @Size(max = Constants.MAX_NAME_LENGTH)
            String fullName,

            @NotBlank(message = "email is required")
            @Email(message = "email must be valid")
            @Size(max = Constants.MAX_EMAIL_LENGTH)
            String email,

            @NotBlank(message = "password is required")
            @Size(min = 8, max = 72, message = "password must be 8 to 72 characters")
            String password,

            @NotBlank(message = "phone is required")
            @Pattern(regexp = Constants.PHONE_REGEX, message = "phone must contain 10 to 15 digits")
            String phone,

            @NotNull(message = "role is required")
            UserRole role) {
    }

    public record UpdateUserStatusRequest(
            @NotNull(message = "active flag is required")
            Boolean active) {
    }

    public record UserProfileResponse(
            Long id,
            String fullName,
            String email,
            String phone,
            UserRole role,
            boolean active,
            LocalDateTime createdAt) {
    }

    public record AuthTokenResponse(
            String tokenType,
            String accessToken,
            String refreshToken,
            long expiresInSeconds,
            UserProfileResponse user) {
    }
}
