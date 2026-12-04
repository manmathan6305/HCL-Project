package com.hcl.vms.core.model;

import com.hcl.vms.core.constant.Constants;
import com.hcl.vms.core.util.ValidationSupport;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Represents a workplace/campus visitor profile including masked PII handling
 * and NFR-P1 30-day ID image retention tracking.
 */
public class Visitor extends BaseEntity {

    private String fullName;
    private String email;
    private String phone;
    private String company;
    private String governmentIdNumber;
    private String idImagePath;
    private LocalDateTime idImageCapturedAt;
    private boolean blacklisted;

    /**
     * Convenience constructor for registering a visitor without an uploaded ID image yet.
     */
    public Visitor(
            long id,
            String fullName,
            String email,
            String phone,
            String company,
            String governmentIdNumber) {
        this(id, fullName, email, phone, company, governmentIdNumber, null, null, false, LocalDateTime.now());
    }

    /**
     * Full constructor with defensive validation and optional ID image retention metadata.
     */
    public Visitor(
            long id,
            String fullName,
            String email,
            String phone,
            String company,
            String governmentIdNumber,
            String idImagePath,
            LocalDateTime idImageCapturedAt,
            boolean blacklisted,
            LocalDateTime createdAt) {
        super(id, "visitorId", createdAt);
        this.fullName = ValidationSupport.requireNonBlank(fullName, "fullName", Constants.MAX_NAME_LENGTH);
        this.email = ValidationSupport.requireValidEmail(email);
        this.phone = ValidationSupport.requireValidPhone(phone);
        this.company = normalizeOptionalCompany(company);
        this.governmentIdNumber = validateGovernmentId(governmentIdNumber);
        setIdImageMetadata(idImagePath, idImageCapturedAt);
        this.blacklisted = blacklisted;
    }

    private String normalizeOptionalCompany(String company) {
        if (company == null || company.isBlank()) {
            return "Independent";
        }
        return ValidationSupport.requireNonBlank(company, "company", Constants.MAX_NAME_LENGTH);
    }

    private String validateGovernmentId(String govId) {
        String trimmed = ValidationSupport.requireNonBlank(govId, "governmentIdNumber", Constants.MAX_NAME_LENGTH);
        if (trimmed.length() < Constants.MIN_GOV_ID_LENGTH) {
            throw new IllegalArgumentException(
                    "governmentIdNumber must be at least " + Constants.MIN_GOV_ID_LENGTH + " characters");
        }
        return trimmed;
    }

    private void setIdImageMetadata(String imagePath, LocalDateTime capturedAt) {
        if (imagePath == null || imagePath.isBlank()) {
            this.idImagePath = null;
            this.idImageCapturedAt = null;
            return;
        }
        this.idImagePath = imagePath.trim();
        this.idImageCapturedAt = capturedAt != null ? capturedAt : LocalDateTime.now();
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public String getCompany() {
        return company;
    }

    public String getGovernmentIdNumber() {
        return governmentIdNumber;
    }

    /**
     * NFR-P4: Returns a masked representation exposing only the trailing 4 characters.
     */
    public String getMaskedGovernmentId() {
        int len = governmentIdNumber.length();
        String suffix = governmentIdNumber.substring(len - Constants.MASK_VISIBLE_SUFFIX_LENGTH);
        return Constants.MASK_PREFIX + suffix;
    }

    public String getIdImagePath() {
        return idImagePath;
    }

    public LocalDateTime getIdImageCapturedAt() {
        return idImageCapturedAt;
    }

    public boolean isBlacklisted() {
        return blacklisted;
    }

    public void attachIdImage(String imagePath, LocalDateTime capturedAt) {
        if (imagePath == null || imagePath.isBlank()) {
            throw new IllegalArgumentException("imagePath must not be blank");
        }
        setIdImageMetadata(imagePath, capturedAt);
        markUpdated();
    }

    /**
     * NFR-P1: Checks whether the stored ID image has exceeded the 30-day retention window.
     */
    public boolean isIdImageRetentionExpired(LocalDateTime referenceTime) {
        ValidationSupport.requireNonNullValue(referenceTime, "referenceTime");
        if (idImagePath == null || idImageCapturedAt == null) {
            return false;
        }
        LocalDateTime expiryThreshold = idImageCapturedAt.plusDays(Constants.ID_IMAGE_RETENTION_DAYS);
        return !referenceTime.isBefore(expiryThreshold);
    }

    public void purgeIdImage() {
        this.idImagePath = null;
        this.idImageCapturedAt = null;
        markUpdated();
    }

    public void updateContactInfo(String newEmail, String newPhone, String newCompany) {
        this.email = ValidationSupport.requireValidEmail(newEmail);
        this.phone = ValidationSupport.requireValidPhone(newPhone);
        this.company = normalizeOptionalCompany(newCompany);
        markUpdated();
    }

    public void markBlacklisted() {
        this.blacklisted = true;
        markUpdated();
    }

    public void clearBlacklist() {
        this.blacklisted = false;
        markUpdated();
    }

    @Override
    public String entitySummary() {
        return "Visitor#" + getId() + " (" + fullName + ", govId=" + getMaskedGovernmentId()
                + ", blacklisted=" + blacklisted + ")";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Visitor other) || !super.equals(o)) {
            return false;
        }
        return Objects.equals(email, other.email);
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), email);
    }

    @Override
    public String toString() {
        return "Visitor{id=" + getId()
                + ", fullName='" + fullName + '\''
                + ", company='" + company + '\''
                + ", governmentId='" + getMaskedGovernmentId() + '\''
                + ", blacklisted=" + blacklisted
                + '}';
    }
}
