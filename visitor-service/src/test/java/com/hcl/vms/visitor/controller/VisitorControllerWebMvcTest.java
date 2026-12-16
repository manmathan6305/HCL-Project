package com.hcl.vms.visitor.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hcl.vms.core.exception.ResourceNotFoundException;
import com.hcl.vms.visitor.TestJwtHelper;
import com.hcl.vms.visitor.dto.RegisterVisitorRequest;
import com.hcl.vms.visitor.dto.VisitorSummaryResponse;
import com.hcl.vms.visitor.exception.GlobalExceptionHandler;
import com.hcl.vms.visitor.security.VisitorJwtAuthenticationFilter;
import com.hcl.vms.visitor.security.VisitorJwtProperties;
import com.hcl.vms.visitor.security.VisitorSecurityConfig;
import com.hcl.vms.visitor.service.VisitorDirectoryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(VisitorController.class)
@ActiveProfiles("test")
@EnableConfigurationProperties(VisitorJwtProperties.class)
@Import({VisitorSecurityConfig.class, GlobalExceptionHandler.class, VisitorJwtAuthenticationFilter.class})
class VisitorControllerWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private VisitorDirectoryService visitorDirectoryService;

    @Test
    void shouldReturnCreatedOnValidVisitorRegistrationAnd400OnValidationFailure() throws Exception {
        VisitorSummaryResponse saved = new VisitorSummaryResponse(
                11L, "Neha Kulkarni", "neha.kulkarni@partner.io", "Kulkarni Labs",
                "****8899", false, LocalDateTime.now());
        when(visitorDirectoryService.registerVisitor(any(RegisterVisitorRequest.class))).thenReturn(saved);

        RegisterVisitorRequest valid = new RegisterVisitorRequest(
                "Neha Kulkarni", "neha.kulkarni@partner.io", "9876509876",
                "Kulkarni Labs", "DL-2026-8899", "uploads/ids/neha.png");

        mockMvc.perform(post("/api/v1/visitors")
                        .header("Authorization", TestJwtHelper.securityBearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(valid)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", is(11)))
                .andExpect(jsonPath("$.maskedGovernmentId", is("****8899")));

        RegisterVisitorRequest invalid = new RegisterVisitorRequest(
                "", "bad-email", "12", "Co", "12", null);
        mockMvc.perform(post("/api/v1/visitors")
                        .header("Authorization", TestJwtHelper.securityBearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode", is("VMS-VALIDATION-400")));

        verify(visitorDirectoryService, times(1)).registerVisitor(any(RegisterVisitorRequest.class));
    }

    @Test
    void shouldEnforceRoleBasedAccessOnVisitorListEndpoint() throws Exception {
        mockMvc.perform(get("/api/v1/visitors"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode", is("VMS-AUTH-401")));

        mockMvc.perform(get("/api/v1/visitors")
                        .header("Authorization", TestJwtHelper.visitorBearer()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode", is("VMS-AUTH-403")));

        VisitorSummaryResponse match = new VisitorSummaryResponse(
                2L, "Meera Rao", "meera.rao@partner.com", "PartnerCo",
                "****8877", false, LocalDateTime.now());
        when(visitorDirectoryService.searchVisitors("Meera")).thenReturn(List.of(match));

        mockMvc.perform(get("/api/v1/visitors").param("query", "Meera")
                        .header("Authorization", TestJwtHelper.securityBearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].fullName", is("Meera Rao")));
    }

    @Test
    void shouldReturn404FromGlobalExceptionHandlerWhenVisitorMissing() throws Exception {
        when(visitorDirectoryService.getVisitorById(999L))
                .thenThrow(new ResourceNotFoundException("Visitor", 999L));

        mockMvc.perform(get("/api/v1/visitors/999")
                        .header("Authorization", TestJwtHelper.hostBearer()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode", is("VMS-NOT-FOUND-404")));
    }
}
