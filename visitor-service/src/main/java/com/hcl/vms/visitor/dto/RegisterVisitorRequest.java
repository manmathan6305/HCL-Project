package com.hcl.vms.visitor.dto;

import com.hcl.vms.core.constant.Constants;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Validated request DTO for registering a visitor profile (FR1/FR2/Visitor portal).
 */
public record RegisterVisitorRequest(
        @NotBlank(message = "fullName is required")
        @Size(max = Constants.MAX_NAME_LENGTH, message = "fullName must not exceed 100 characters")
        String fullName,

        @NotBlank(message = "email is required")
        @Email(message = "email must be a valid email address")
        @Size(max = Constants.MAX_EMAIL_LENGTH, message = "email must not exceed 150 characters")
        String email,

        @NotBlank(message = "phone is required")
        @Pattern(regexp = Constants.PHONE_REGEX, message = "phone must contain 10 to 15 digits")
        String phone,

        @Size(max = Constants.MAX_NAME_LENGTH, message = "company must not exceed 100 characters")
        String company,

        @NotBlank(message = "govIdNumber is required")
        @Size(min = Constants.MIN_GOV_ID_LENGTH, max = 80,
                message = "govIdNumber must be between 4 and 80 characters")
        String govIdNumber,

        @Size(max = 255, message = "idImagePath must not exceed 255 characters")
        String idImagePath) {
}
