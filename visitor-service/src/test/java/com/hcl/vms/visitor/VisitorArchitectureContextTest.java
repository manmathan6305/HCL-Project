package com.hcl.vms.visitor;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class VisitorArchitectureContextTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void shouldExposeProfileHealthAndActuatorEndpoints() throws Exception {
        mockMvc.perform(get("/api/v1/visitors/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.serviceName", is("visitor-service")))
                .andExpect(jsonPath("$.environmentMode", is("test")))
                .andExpect(jsonPath("$.idRetentionDays", is(30)));

        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("UP")));
    }

    @Test
    void shouldWireLayeredControllerServiceRepositoryForVisitorsAndVisits() throws Exception {
        mockMvc.perform(get("/api/v1/visitors")
                        .header("Authorization", TestJwtHelper.securityBearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].maskedGovernmentId", is("****1234")));

        mockMvc.perform(get("/api/v1/visits")
                        .header("Authorization", TestJwtHelper.securityBearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].visitType", is("PRE_REGISTERED")))
                .andExpect(jsonPath("$[0].status", is("PENDING")));
    }
}
