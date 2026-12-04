package com.hcl.vms.core.app;

import com.hcl.vms.core.collection.GateQueueManager;
import com.hcl.vms.core.collection.VisitComparators;
import com.hcl.vms.core.collection.VisitorVisitDirectory;
import com.hcl.vms.core.constant.Constants;
import com.hcl.vms.core.enums.UserRole;
import com.hcl.vms.core.enums.VisitStatus;
import com.hcl.vms.core.enums.VisitType;
import com.hcl.vms.core.exception.BlacklistedVisitorException;
import com.hcl.vms.core.exception.InvalidPassException;
import com.hcl.vms.core.exception.InvalidVisitRequestException;
import com.hcl.vms.core.exception.UnauthorizedOperationException;
import com.hcl.vms.core.memory.VisitorIdRetentionBuffer;
import com.hcl.vms.core.model.BaseEntity;
import com.hcl.vms.core.model.User;
import com.hcl.vms.core.model.Visit;
import com.hcl.vms.core.model.Visitor;
import com.hcl.vms.core.policy.ApprovalDecision;
import com.hcl.vms.core.repository.InMemoryRepository;
import com.hcl.vms.core.util.GenericCollections;
import com.hcl.vms.core.validation.VisitIntakeCoordinator;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Integrated Core Java engine unifying Days 1-6 components to demonstrate FR1-FR8 end-to-end.
 */
public class CoreVisitorManagementEngine {

    private static final String HMAC_ALGORITHM = "HmacSHA256";

    private final InMemoryRepository<User, Long> userRepository =
            new InMemoryRepository<>("User", BaseEntity::getId);
    private final InMemoryRepository<Visitor, Long> visitorRepository =
            new InMemoryRepository<>("Visitor", BaseEntity::getId);
    private final InMemoryRepository<Visit, Long> visitRepository =
            new InMemoryRepository<>("Visit", BaseEntity::getId);
    private final InMemoryRepository<SignedVisitorPass, Long> passRepository =
            new InMemoryRepository<>("SignedVisitorPass", BaseEntity::getId);

    private final VisitorVisitDirectory directory = new VisitorVisitDirectory();
    private final GateQueueManager queueManager = new GateQueueManager();
    private final VisitIntakeCoordinator intakeCoordinator = new VisitIntakeCoordinator();
    private final VisitorIdRetentionBuffer idImageBuffer = new VisitorIdRetentionBuffer(100);
    private final List<GateEventRecord> gateEvents = new ArrayList<>();
    private final Map<Long, SignedVisitorPass> passByVisitId = new HashMap<>();

    private final AtomicLong visitIdSeq = new AtomicLong(1000L);
    private final AtomicLong passIdSeq = new AtomicLong(5000L);
    private final AtomicLong eventIdSeq = new AtomicLong(9000L);

    private final byte[] signingKeyBytes;

    public CoreVisitorManagementEngine(String hmacSecret) {
        if (hmacSecret == null || hmacSecret.isBlank()) {
            throw new IllegalArgumentException("hmacSecret must not be blank");
        }
        this.signingKeyBytes = hmacSecret.getBytes(StandardCharsets.UTF_8);
    }

    public User registerUser(User user) {
        return userRepository.save(user);
    }

    public Visitor registerVisitor(Visitor visitor, byte[] optionalIdImage, LocalDateTime capturedAt) {
        visitorRepository.save(visitor);
        directory.registerVisitor(visitor);
        if (optionalIdImage != null && optionalIdImage.length > 0) {
            idImageBuffer.store(visitor.getId(), optionalIdImage, capturedAt);
        }
        return visitor;
    }

    /**
     * FR1: Host pre-registers a visitor with a specific time window.
     */
    public Visit preRegisterVisit(
            long hostUserId,
            long visitorId,
            String purpose,
            LocalDateTime start,
            LocalDateTime end) {
        User host = userRepository.findByIdOrThrow(hostUserId);
        if (host.getRole() != UserRole.HOST && host.getRole() != UserRole.ADMIN) {
            throw new UnauthorizedOperationException("Only HOST or ADMIN can pre-register visits");
        }
        visitorRepository.findByIdOrThrow(visitorId);

        Visit visit = new Visit(
                visitIdSeq.incrementAndGet(),
                visitorId,
                hostUserId,
                purpose,
                VisitType.PRE_REGISTERED,
                start,
                end,
                hostUserId);
        visitRepository.save(visit);
        directory.recordVisit(visit);
        return visit;
    }

    /**
     * FR2: Security registers a walk-in visitor and enqueues the request for host approval.
     */
    public Visit registerWalkInVisit(
            long securityUserId,
            long hostUserId,
            long visitorId,
            String purpose,
            LocalDateTime start,
            LocalDateTime end) {
        User security = userRepository.findByIdOrThrow(securityUserId);
        if (security.getRole() != UserRole.SECURITY && security.getRole() != UserRole.ADMIN) {
            throw new UnauthorizedOperationException("Only SECURITY or ADMIN can register walk-in visitors");
        }
        userRepository.findByIdOrThrow(hostUserId);
        visitorRepository.findByIdOrThrow(visitorId);

        Visit walkIn = new Visit(
                visitIdSeq.incrementAndGet(),
                visitorId,
                hostUserId,
                purpose,
                VisitType.WALK_IN,
                start,
                end,
                securityUserId);
        visitRepository.save(walkIn);
        directory.recordVisit(walkIn);
        queueManager.enqueueWalkIn(walkIn);
        return walkIn;
    }

    /**
     * FR3 + FR4: Verifies blacklist status, evaluates approval policy, transitions visit to APPROVED,
     * and generates a unique, HMAC-SHA256 signed, time-bound QR visitor pass.
     */
    public SignedVisitorPass approveVisitAndIssuePass(
            long visitId,
            long approverUserId,
            LocalDateTime approvalTime,
            List<String> auditSink) throws InvalidVisitRequestException, BlacklistedVisitorException {
        Visit visit = visitRepository.findByIdOrThrow(visitId);
        Visitor visitor = visitorRepository.findByIdOrThrow(visit.getVisitorId());
        User host = userRepository.findByIdOrThrow(visit.getHostUserId());
        User approver = userRepository.findByIdOrThrow(approverUserId);
        User creator = userRepository.findByIdOrThrow(visit.getCreatedByUserId());

        if (queueManager.isBlacklisted(visitor)) {
            throw new BlacklistedVisitorException(visitor.getId(), "Matched active blacklist registry (FR3)");
        }

        ApprovalDecision decision = intakeCoordinator.submitAndEvaluate(
                visitor, host, creator, visit, approvalTime, auditSink);

        if (!decision.isApproved() || (approver.getId() != host.getId() && approver.getRole() != UserRole.ADMIN)) {
            throw new InvalidVisitRequestException("Approval denied: " + decision.getReason());
        }

        visit.approve();
        LocalDateTime passEnd = visit.getScheduledStart().plusMinutes(decision.getAllowedPassMinutes());
        if (passEnd.isAfter(visit.getScheduledEnd())) {
            passEnd = visit.getScheduledEnd();
        }

        long passId = passIdSeq.incrementAndGet();
        String passCode = "VMS-PASS-" + passId + "-" + visit.getId();
        String signature = signPass(passId, visit.getId(), visitor.getId(), visit.getScheduledStart(), passEnd, passCode);

        SignedVisitorPass pass = new SignedVisitorPass(
                passId, visit.getId(), visitor.getId(), passCode, visit.getScheduledStart(), passEnd, signature);
        passRepository.save(pass);
        passByVisitId.put(visit.getId(), pass);
        return pass;
    }

    /**
     * FR5: Security scans a QR pass for ENTRY or EXIT, enforcing signature, expiry, blacklist, and order checks.
     */
    public GateEventRecord scanGatePass(
            long securityUserId,
            String passCode,
            String presentedSignature,
            GateEventRecord.EventKind action,
            LocalDateTime scanTime) {
        User security = userRepository.findByIdOrThrow(securityUserId);
        if (security.getRole() != UserRole.SECURITY && security.getRole() != UserRole.ADMIN) {
            throw new UnauthorizedOperationException("Only SECURITY or ADMIN may perform gate scans");
        }
        if (action != GateEventRecord.EventKind.ENTRY && action != GateEventRecord.EventKind.EXIT) {
            throw new IllegalArgumentException("Gate scan action must be ENTRY or EXIT");
        }

        SignedVisitorPass pass = GenericCollections.findFirstMatching(
                        passRepository.findAll(),
                        p -> p.getPassCode().equals(passCode))
                .orElseThrow(() -> new InvalidPassException("Unknown QR pass code: " + passCode));

        if (pass.isRevoked()) {
            throw new InvalidPassException("QR pass has been revoked: " + passCode);
        }

        String expectedSig = signPass(
                pass.getId(), pass.getVisitId(), pass.getVisitorId(),
                pass.getValidFrom(), pass.getValidUntil(), pass.getPassCode());
        if (!MessageDigest.isEqual(
                expectedSig.getBytes(StandardCharsets.UTF_8),
                presentedSignature.getBytes(StandardCharsets.UTF_8))) {
            throw new InvalidPassException("Tampered or invalid QR pass signature");
        }

        Visitor visitor = visitorRepository.findByIdOrThrow(pass.getVisitorId());
        if (queueManager.isBlacklisted(visitor)) {
            throw new InvalidPassException("Entry blocked: visitor is currently blacklisted");
        }

        Visit visit = visitRepository.findByIdOrThrow(pass.getVisitId());
        if (action == GateEventRecord.EventKind.ENTRY) {
            if (!pass.isWithinValidity(scanTime)) {
                throw new InvalidPassException("QR pass is outside its valid time window");
            }
            if (visit.getStatus() == VisitStatus.CHECKED_IN) {
                throw new InvalidPassException("Duplicate entry scan rejected for visit #" + visit.getId());
            }
            visit.checkIn(scanTime);
        } else {
            if (visit.getStatus() != VisitStatus.CHECKED_IN) {
                throw new InvalidPassException("Cannot record EXIT before ENTRY; current status: " + visit.getStatus());
            }
            visit.checkOut(scanTime);
        }

        GateEventRecord event = new GateEventRecord(
                eventIdSeq.incrementAndGet(),
                visit.getId(),
                visitor.getId(),
                action,
                securityUserId,
                scanTime,
                "Gate " + action + " verified for pass " + passCode);
        gateEvents.add(event);
        return event;
    }

    /**
     * FR6: Detects CHECKED_IN visits past their scheduledEnd and raises overstay alerts.
     */
    public List<GateEventRecord> detectOverstayAlerts(long actorUserId, LocalDateTime checkTime) {
        List<GateEventRecord> newAlerts = new ArrayList<>();
        for (Visit visit : visitRepository.findAll()) {
            if (visit.isOverdue(checkTime)) {
                boolean alreadyAlerted = gateEvents.stream().anyMatch(e ->
                        e.getVisitId() == visit.getId() && e.getKind() == GateEventRecord.EventKind.OVERSTAY_ALERT);
                if (!alreadyAlerted) {
                    GateEventRecord alert = new GateEventRecord(
                            eventIdSeq.incrementAndGet(),
                            visit.getId(),
                            visit.getVisitorId(),
                            GateEventRecord.EventKind.OVERSTAY_ALERT,
                            actorUserId,
                            checkTime,
                            "Visitor overdue past " + visit.getScheduledEnd());
                    gateEvents.add(alert);
                    newAlerts.add(alert);
                }
            }
        }
        return newAlerts;
    }

    /**
     * FR7: Admin adds a blacklist identifier and revokes any active passes for matching visitors.
     */
    public void addBlacklistEntry(long adminUserId, String identifier) {
        User admin = userRepository.findByIdOrThrow(adminUserId);
        if (admin.getRole() != UserRole.ADMIN) {
            throw new UnauthorizedOperationException("Only ADMIN may manage blacklist records (FR7)");
        }
        queueManager.addBlacklistIdentifier(identifier);
        for (Visitor visitor : visitorRepository.findAll()) {
            if (queueManager.isBlacklisted(visitor)) {
                visitor.markBlacklisted();
                for (Visit visit : directory.filterVisits(VisitStatus.APPROVED, null, VisitComparators.BY_SCHEDULE_ASC)) {
                    if (visit.getVisitorId() == visitor.getId()) {
                        SignedVisitorPass pass = passByVisitId.get(visit.getId());
                        if (pass != null) {
                            pass.revoke();
                        }
                    }
                }
            }
        }
    }

    public boolean removeBlacklistEntry(long adminUserId, String identifier) {
        User admin = userRepository.findByIdOrThrow(adminUserId);
        if (admin.getRole() != UserRole.ADMIN) {
            throw new UnauthorizedOperationException("Only ADMIN may remove blacklist records (FR7)");
        }
        return queueManager.removeBlacklistIdentifier(identifier);
    }

    /**
     * FR8: Admin generates daily and date-range visitor report summaries.
     */
    public Map<LocalDate, Map<VisitStatus, Integer>> generateVisitReport(long adminUserId) {
        User admin = userRepository.findByIdOrThrow(adminUserId);
        if (admin.getRole() != UserRole.ADMIN) {
            throw new UnauthorizedOperationException("Only ADMIN may view visitor reports (FR8)");
        }
        Map<LocalDate, Map<VisitStatus, Integer>> report = new java.util.TreeMap<>();
        for (Map.Entry<LocalDate, List<Visit>> dayEntry : directory.getVisitsGroupedBySortedDate().entrySet()) {
            Map<VisitStatus, Integer> statusCounts = new EnumMap<>(VisitStatus.class);
            for (Visit visit : dayEntry.getValue()) {
                statusCounts.merge(visit.getStatus(), 1, Integer::sum);
            }
            report.put(dayEntry.getKey(), statusCounts);
        }
        return report;
    }

    public int runThirtyDayIdPurge(LocalDateTime referenceTime) {
        int bufferPurged = idImageBuffer.purgeExpiredImages(referenceTime);
        for (Visitor visitor : visitorRepository.findAll()) {
            if (visitor.isIdImageRetentionExpired(referenceTime)) {
                visitor.purgeIdImage();
            }
        }
        return bufferPurged;
    }

    public List<GateEventRecord> getGateEventsSnapshot() {
        return List.copyOf(gateEvents);
    }

    public int getPendingWalkInQueueSize() {
        return queueManager.queueSize();
    }

    public long getMaxScanBudgetMs() {
        return Constants.MAX_GATE_SCAN_LATENCY_MS;
    }

    private String signPass(
            long passId,
            long visitId,
            long visitorId,
            LocalDateTime validFrom,
            LocalDateTime validUntil,
            String passCode) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(signingKeyBytes, HMAC_ALGORITHM));
            String payload = passId + "|" + visitId + "|" + visitorId + "|" + validFrom + "|" + validUntil + "|" + passCode;
            byte[] raw = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
        } catch (NoSuchAlgorithmException | InvalidKeyException ex) {
            throw new IllegalStateException("Unable to compute HMAC-SHA256 pass signature", ex);
        }
    }
}
