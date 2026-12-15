package com.hcl.vms.visitor.dto;

import com.hcl.vms.core.constant.Constants;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Validated request DTO for updating mutable visitor contact details.
 */
public record UpdateVisitorRequest(
        @NotBlank(message = "fullName is required")
        @Size(max = Constants.MAX_NAME_LENGTH, message = "fullName must not exceed 100 characters")
        String fullName,

        @NotBlank(message = "phone is required")
        @Pattern(regexp = Constants.PHONE_REGEX, message = "phone must contain 10 to 15 digits")
        String phone,

        @Size(max = Constants.MAX_NAME_LENGTH, message = "company must not exceed 100 characters")
        String company) {
}
