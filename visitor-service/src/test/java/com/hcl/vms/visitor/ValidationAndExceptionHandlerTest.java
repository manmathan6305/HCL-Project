package com.hcl.vms.visitor;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hcl.vms.visitor.dto.PreRegisterVisitRequest;
import com.hcl.vms.visitor.dto.RegisterVisitorRequest;
import com.hcl.vms.visitor.dto.RescheduleVisitRequest;
import com.hcl.vms.visitor.dto.VisitDecisionRequest;
import com.hcl.vms.visitor.entity.HostEntity;
import com.hcl.vms.visitor.entity.VisitorEntity;
import com.hcl.vms.visitor.repository.HostRepository;
import com.hcl.vms.visitor.repository.VisitorRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ValidationAndExceptionHandlerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private VisitorRepository visitorRepository;

    @Autowired
    private HostRepository hostRepository;

    @Test
    void shouldReturn400WithFieldErrorsOnBeanValidationAndCustomTimeWindowFailures() throws Exception {
        RegisterVisitorRequest invalidVisitor = new RegisterVisitorRequest(
                "", "not-an-email", "123", "Org", "AB", null);

        mockMvc.perform(post("/api/v1/visitors")
                        .header("Authorization", TestJwtHelper.securityBearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidVisitor)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.errorCode", is("VMS-VALIDATION-400")))
                .andExpect(jsonPath("$.fieldErrors", hasSize(greaterThanOrEqualTo(4))));

        LocalDateTime start = LocalDateTime.of(2026, 12, 25, 10, 0);
        PreRegisterVisitRequest tooShortWindow = new PreRegisterVisitRequest(
                1L, 1L, "Too short", start, start.plusMinutes(5));

        mockMvc.perform(post("/api/v1/visits/pre-register")
                        .header("Authorization", TestJwtHelper.hostBearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(tooShortWindow)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode", is("VMS-VALIDATION-400")))
                .andExpect(jsonPath("$.fieldErrors[0].field", is("scheduledEnd")))
                .andExpect(jsonPath("$.fieldErrors[0].message", containsString("15 minutes")));
    }

    @Test
    void shouldReturn404And409ForMissingRecordsBlacklistAndInvalidState() throws Exception {
        mockMvc.perform(get("/api/v1/visitors/99999")
                        .header("Authorization", TestJwtHelper.securityBearer()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)))
                .andExpect(jsonPath("$.errorCode", is("VMS-NOT-FOUND-404")));

        // Blacklist conflict (409) via HTTP endpoint
        VisitorEntity visitor2 = visitorRepository.findById(2L).orElseThrow();
        visitor2.setBlacklisted(true);
        visitorRepository.saveAndFlush(visitor2);

        LocalDateTime start = LocalDateTime.of(2026, 12, 26, 10, 0);
        PreRegisterVisitRequest preReg = new PreRegisterVisitRequest(
                2L, 1L, "Blacklist HTTP test", start, start.plusHours(1));
        String created = mockMvc.perform(post("/api/v1/visits/pre-register")
                        .header("Authorization", TestJwtHelper.hostBearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(preReg)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long visitId = objectMapper.readTree(created).get("id").asLong();

        mockMvc.perform(post("/api/v1/visits/{id}/approve", visitId)
                        .header("Authorization", TestJwtHelper.hostBearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new VisitDecisionRequest(3L, "Approve"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status", is(409)))
                .andExpect(jsonPath("$.errorCode", is("VMS-BLACKLIST-001")));

        // Overlapping active visit business validation (400)
        PreRegisterVisitRequest overlapping = new PreRegisterVisitRequest(
                2L, 1L, "Overlapping window", start.plusMinutes(30), start.plusHours(2));
        mockMvc.perform(post("/api/v1/visits/pre-register")
                        .header("Authorization", TestJwtHelper.hostBearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(overlapping)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode", is("VMS-VISIT-400")));

        // Unavailable host business validation (400)
        HostEntity host = hostRepository.findById(1L).orElseThrow();
        host.setAvailable(false);
        hostRepository.saveAndFlush(host);
        PreRegisterVisitRequest hostBusy = new PreRegisterVisitRequest(
                1L, 1L, "Host unavailable", start.plusDays(2), start.plusDays(2).plusHours(1));
        mockMvc.perform(post("/api/v1/visits/pre-register")
                        .header("Authorization", TestJwtHelper.hostBearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(hostBusy)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode", is("VMS-VISIT-400")));

        // Illegal state transition (409) after rejecting visit
        mockMvc.perform(post("/api/v1/visits/{id}/reject", visitId)
                        .header("Authorization", TestJwtHelper.hostBearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new VisitDecisionRequest(3L, "Rejected"))))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/v1/visits/{id}/schedule", visitId)
                        .header("Authorization", TestJwtHelper.hostBearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new RescheduleVisitRequest(start.plusDays(3), start.plusDays(3).plusHours(1)))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode", is("VMS-CONFLICT-409")));
    }

    @Test
    void shouldExposeOpenApiSpecificationDocument() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title", is("VMS Visitor Service API (JFS-50)")))
                .andExpect(jsonPath("$.paths['/api/v1/visits/pre-register']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/visitors']").exists());
    }
}
