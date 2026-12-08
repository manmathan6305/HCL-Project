package com.hcl.vms.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "visitor")
public class VisitorEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    @Column(name = "email", nullable = false, unique = true, length = 150)
    private String email;

    @Column(name = "phone", nullable = false, length = 20)
    private String phone;

    @Column(name = "company", nullable = false, length = 120)
    private String company = "Independent";

    @Column(name = "gov_id_number", nullable = false, length = 80)
    private String govIdNumber;

    @Column(name = "id_image_path", length = 255)
    private String idImagePath;

    @Column(name = "id_image_captured_at")
    private LocalDateTime idImageCapturedAt;

    @Column(name = "blacklisted", nullable = false)
    private boolean blacklisted;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) {
            createdAt = now;
        }
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getCompany() { return company; }
    public void setCompany(String company) { this.company = company; }
    public String getGovIdNumber() { return govIdNumber; }
    public void setGovIdNumber(String govIdNumber) { this.govIdNumber = govIdNumber; }
    public String getIdImagePath() { return idImagePath; }
    public void setIdImagePath(String idImagePath) { this.idImagePath = idImagePath; }
    public LocalDateTime getIdImageCapturedAt() { return idImageCapturedAt; }
    public void setIdImageCapturedAt(LocalDateTime idImageCapturedAt) { this.idImageCapturedAt = idImageCapturedAt; }
    public boolean isBlacklisted() { return blacklisted; }
    public void setBlacklisted(boolean blacklisted) { this.blacklisted = blacklisted; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
