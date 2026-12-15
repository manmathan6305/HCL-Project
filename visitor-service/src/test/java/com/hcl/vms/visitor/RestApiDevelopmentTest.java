package com.hcl.vms.visitor;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hcl.vms.core.exception.BlacklistedVisitorException;
import com.hcl.vms.visitor.dto.PreRegisterVisitRequest;
import com.hcl.vms.visitor.dto.RegisterVisitorRequest;
import com.hcl.vms.visitor.dto.RescheduleVisitRequest;
import com.hcl.vms.visitor.dto.UpdateVisitorRequest;
import com.hcl.vms.visitor.dto.VisitDecisionRequest;
import com.hcl.vms.visitor.dto.VisitorSelfVisitRequest;
import com.hcl.vms.visitor.dto.WalkInVisitRequest;
import com.hcl.vms.visitor.entity.VisitorEntity;
import com.hcl.vms.visitor.repository.VisitorRepository;
import com.hcl.vms.visitor.service.VisitManagementService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class RestApiDevelopmentTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private VisitorRepository visitorRepository;

    @Autowired
    private VisitManagementService visitManagementService;

    @Test
    void shouldCreateSearchUpdateVisitorsAndListHosts() throws Exception {
        RegisterVisitorRequest registerReq = new RegisterVisitorRequest(
                "Neha Kulkarni",
                "neha.kulkarni@partner.io",
                "9876509876",
                "Kulkarni Labs",
                "DL-2026-8899",
                "uploads/ids/neha.png");

        String createBody = mockMvc.perform(post("/api/v1/visitors")
                        .header("Authorization", TestJwtHelper.securityBearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fullName", is("Neha Kulkarni")))
                .andExpect(jsonPath("$.maskedGovernmentId", is("****8899")))
                .andReturn().getResponse().getContentAsString();

        long visitorId = objectMapper.readTree(createBody).get("id").asLong();

        mockMvc.perform(get("/api/v1/visitors").param("query", "Neha")
                        .header("Authorization", TestJwtHelper.securityBearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        UpdateVisitorRequest updateReq = new UpdateVisitorRequest(
                "Neha K. Sharma", "9876501111", "Sharma Tech");
        mockMvc.perform(put("/api/v1/visitors/{id}", visitorId)
                        .header("Authorization", TestJwtHelper.securityBearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName", is("Neha K. Sharma")))
                .andExpect(jsonPath("$.company", is("Sharma Tech")));

        mockMvc.perform(get("/api/v1/hosts")
                        .header("Authorization", TestJwtHelper.hostBearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].employeeCode", is("EMP-103")));
    }

    @Test
    void shouldHandlePreRegWalkInPatchApprovalsAndNestedResource() throws Exception {
        LocalDateTime start = LocalDateTime.of(2026, 12, 20, 10, 0);
        LocalDateTime end = LocalDateTime.of(2026, 12, 20, 12, 0);

        // 1. FR1 Pre-registration + PATCH schedule + Approve + Nested GET /approvals
        PreRegisterVisitRequest preReg = new PreRegisterVisitRequest(
                1L, 1L, "Security Audit", start, end);
        String preRegJson = mockMvc.perform(post("/api/v1/visits/pre-register")
                        .header("Authorization", TestJwtHelper.hostBearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(preReg)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.visitType", is("PRE_REGISTERED")))
                .andExpect(jsonPath("$.status", is("PENDING")))
                .andReturn().getResponse().getContentAsString();
        long preRegId = objectMapper.readTree(preRegJson).get("id").asLong();

        RescheduleVisitRequest patchReq = new RescheduleVisitRequest(
                start.plusHours(1), end.plusHours(1));
        mockMvc.perform(patch("/api/v1/visits/{id}/schedule", preRegId)
                        .header("Authorization", TestJwtHelper.hostBearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(patchReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.scheduledStart", is("2026-12-20T11:00:00")));

        VisitDecisionRequest approveReq = new VisitDecisionRequest(3L, "Verified NDA");
        mockMvc.perform(post("/api/v1/visits/{id}/approve", preRegId)
                        .header("Authorization", TestJwtHelper.hostBearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(approveReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("APPROVED")));

        mockMvc.perform(get("/api/v1/visits/{id}/approvals", preRegId)
                        .header("Authorization", TestJwtHelper.hostBearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].decision", is("APPROVED")))
                .andExpect(jsonPath("$[0].blacklistChecked", is(true)));

        // 2. FR2 Walk-in + Reject + Filter query
        WalkInVisitRequest walkIn = new WalkInVisitRequest(
                2L, 1L, 2L, "Unscheduled hardware drop", start, end);
        String walkInJson = mockMvc.perform(post("/api/v1/visits/walk-in")
                        .header("Authorization", TestJwtHelper.securityBearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(walkIn)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.visitType", is("WALK_IN")))
                .andReturn().getResponse().getContentAsString();
        long walkInId = objectMapper.readTree(walkInJson).get("id").asLong();

        mockMvc.perform(post("/api/v1/visits/{id}/reject", walkInId)
                        .header("Authorization", TestJwtHelper.hostBearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new VisitDecisionRequest(3L, "No PO reference"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("REJECTED")));

        // 3. Visitor self-request + PATCH cancel
        VisitorSelfVisitRequest selfReq = new VisitorSelfVisitRequest(
                1L, 1L, 4L, "Campus tour", start.plusDays(1), end.plusDays(1));
        String selfJson = mockMvc.perform(post("/api/v1/visits/request")
                        .header("Authorization", TestJwtHelper.visitorBearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(selfReq)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode selfNode = objectMapper.readTree(selfJson);
        long selfVisitId = selfNode.get("id").asLong();

        mockMvc.perform(patch("/api/v1/visits/{id}/cancel", selfVisitId)
                        .header("Authorization", TestJwtHelper.visitorBearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("CANCELLED")));

        mockMvc.perform(get("/api/v1/visits").param("status", "CANCELLED")
                        .header("Authorization", TestJwtHelper.adminBearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void shouldBlockBlacklistedVisitorApproval() throws Exception {
        VisitorEntity blacklisted = visitorRepository.findById(2L).orElseThrow();
        blacklisted.setBlacklisted(true);
        visitorRepository.saveAndFlush(blacklisted);

        PreRegisterVisitRequest req = new PreRegisterVisitRequest(
                2L, 1L, "Blocked check",
                LocalDateTime.of(2026, 12, 22, 10, 0),
                LocalDateTime.of(2026, 12, 22, 11, 0));
        long visitId = visitManagementService.preRegisterVisit(req).id();

        assertThrows(BlacklistedVisitorException.class,
                () -> visitManagementService.approveVisit(visitId, new VisitDecisionRequest(3L, "Attempt")));
    }
}

