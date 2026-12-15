package com.hcl.vms.visitor;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hcl.vms.core.enums.UserRole;
import com.hcl.vms.visitor.dto.PreRegisterVisitRequest;
import com.hcl.vms.visitor.dto.VisitDecisionRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class VisitorAuthorizationRbacTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void shouldRejectUnauthenticatedAndUnauthorizedRoleRequests() throws Exception {
        // Unauthenticated -> 401
        mockMvc.perform(get("/api/v1/visits"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode", is("VMS-AUTH-401")));

        // VISITOR cannot pre-register (HOST/ADMIN only) -> 403
        LocalDateTime start = LocalDateTime.of(2026, 12, 28, 10, 0);
        PreRegisterVisitRequest preReg = new PreRegisterVisitRequest(
                1L, 1L, "Unauthorized pre-reg", start, start.plusHours(1));
        mockMvc.perform(post("/api/v1/visits/pre-register")
                        .header("Authorization", TestJwtHelper.visitorBearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(preReg)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode", is("VMS-AUTH-403")));

        // SECURITY cannot approve visits (HOST/ADMIN only) -> 403
        mockMvc.perform(post("/api/v1/visits/1/approve")
                        .header("Authorization", TestJwtHelper.securityBearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new VisitDecisionRequest(2L, "Sec attempt"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldPreventIdorAcrossDifferentHostsAndVisitors() throws Exception {
        String otherHostToken = TestJwtHelper.bearerToken(99L, "other.host@vms.local", UserRole.HOST);
        String otherVisitorToken = TestJwtHelper.bearerToken(44L, "other.visitor@vms.local", UserRole.VISITOR);

        // Host #99 cannot approve Visit #1 owned by Host #3 (EMP-103)
        mockMvc.perform(post("/api/v1/visits/1/approve")
                        .header("Authorization", otherHostToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new VisitDecisionRequest(99L, "IDOR attempt"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode", is("VMS-AUTH-403")));

        // Visitor #44 cannot view Visit #1 created by Host #3
        mockMvc.perform(get("/api/v1/visits/1")
                        .header("Authorization", otherVisitorToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode", is("VMS-AUTH-403")));

        // Assigned Host #3 CAN view Visit #1
        mockMvc.perform(get("/api/v1/visits/1")
                        .header("Authorization", TestJwtHelper.hostBearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(1)));
    }
}
