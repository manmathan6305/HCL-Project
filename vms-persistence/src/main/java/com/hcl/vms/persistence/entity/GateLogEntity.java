package com.hcl.vms.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "gate_log")
public class GateLogEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pass_id", nullable = false)
    private PassEntity pass;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "visit_id", nullable = false)
    private VisitEntity visit;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "security_user_id", nullable = false)
    private AppUserEntity securityUser;

    @Column(name = "action", nullable = false, length = 20)
    private String action;

    @Column(name = "gate_name", nullable = false, length = 60)
    private String gateName = "MAIN-GATE";

    @Column(name = "scan_result", nullable = false, length = 30)
    private String scanResult;

    @Column(name = "latency_ms", nullable = false)
    private int latencyMs;

    @Column(name = "notes", length = 250)
    private String notes;

    @Column(name = "scanned_at", nullable = false)
    private LocalDateTime scannedAt;

    @PrePersist
    void onCreate() {
        if (scannedAt == null) {
            scannedAt = LocalDateTime.now();
        }
    }

    public Long getId() { return id; }
    public PassEntity getPass() { return pass; }
    public void setPass(PassEntity pass) { this.pass = pass; }
    public VisitEntity getVisit() { return visit; }
    public void setVisit(VisitEntity visit) { this.visit = visit; }
    public AppUserEntity getSecurityUser() { return securityUser; }
    public void setSecurityUser(AppUserEntity securityUser) { this.securityUser = securityUser; }
    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }
    public String getGateName() { return gateName; }
    public void setGateName(String gateName) { this.gateName = gateName; }
    public String getScanResult() { return scanResult; }
    public void setScanResult(String scanResult) { this.scanResult = scanResult; }
    public int getLatencyMs() { return latencyMs; }
    public void setLatencyMs(int latencyMs) { this.latencyMs = latencyMs; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public LocalDateTime getScannedAt() { return scannedAt; }
}
