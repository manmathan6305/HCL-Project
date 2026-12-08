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
@Table(name = "approval")
public class ApprovalEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "visit_id", nullable = false)
    private VisitEntity visit;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "approver_user_id", nullable = false)
    private AppUserEntity approverUser;

    @Column(name = "decision", nullable = false, length = 20)
    private String decision;

    @Column(name = "blacklist_checked", nullable = false)
    private boolean blacklistChecked = true;

    @Column(name = "remarks", length = 250)
    private String remarks;

    @Column(name = "decided_at", nullable = false)
    private LocalDateTime decidedAt;

    @PrePersist
    void onCreate() {
        if (decidedAt == null) {
            decidedAt = LocalDateTime.now();
        }
    }

    public Long getId() { return id; }
    public VisitEntity getVisit() { return visit; }
    public void setVisit(VisitEntity visit) { this.visit = visit; }
    public AppUserEntity getApproverUser() { return approverUser; }
    public void setApproverUser(AppUserEntity approverUser) { this.approverUser = approverUser; }
    public String getDecision() { return decision; }
    public void setDecision(String decision) { this.decision = decision; }
    public boolean isBlacklistChecked() { return blacklistChecked; }
    public void setBlacklistChecked(boolean blacklistChecked) { this.blacklistChecked = blacklistChecked; }
    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
    public LocalDateTime getDecidedAt() { return decidedAt; }
}
