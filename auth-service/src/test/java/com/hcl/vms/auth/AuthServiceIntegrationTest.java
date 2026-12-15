package com.hcl.vms.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hcl.vms.auth.dto.AuthDtos.CreateStaffUserRequest;
import com.hcl.vms.auth.dto.AuthDtos.LoginRequest;
import com.hcl.vms.auth.dto.AuthDtos.RefreshTokenRequest;
import com.hcl.vms.auth.dto.AuthDtos.RegisterRequest;
import com.hcl.vms.auth.dto.AuthDtos.UpdateUserStatusRequest;
import com.hcl.vms.auth.entity.AppUserEntity;
import com.hcl.vms.auth.entity.RoleEntity;
import com.hcl.vms.auth.repository.AppUserRepository;
import com.hcl.vms.auth.repository.RoleRepository;
import com.hcl.vms.core.enums.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuthServiceIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AppUserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String adminSeedPass;

    @BeforeEach
    void setUpAdmin() {
        adminSeedPass = "AdminPass#2026";
        if (!userRepository.existsByEmailIgnoreCase("admin@vms.local")) {
            RoleEntity adminRole = roleRepository.findByName(UserRole.ADMIN).orElseThrow();
            AppUserEntity admin = new AppUserEntity();
            admin.setRole(adminRole);
            admin.setFullName("Kavya Admin");
            admin.setEmail("admin@vms.local");
            admin.setPasswordHash(passwordEncoder.encode(adminSeedPass));
            admin.setPhone("9876543210");
            admin.setActive(true);
            userRepository.saveAndFlush(admin);
        }
    }

    @Test
    void shouldRegisterLoginRefreshAndLogoutWithBcryptAndJwt() throws Exception {
        RegisterRequest registerReq = new RegisterRequest(
                "Arjun Visitor", "arjun@visitor.io", "Pass@2026!", "9123456789");

        String registerJson = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tokenType", is("Bearer")))
                .andExpect(jsonPath("$.user.role", is("VISITOR")))
                .andReturn().getResponse().getContentAsString();

        // Password must be BCrypt-hashed in DB
        AppUserEntity savedUser = userRepository.findByEmailIgnoreCase("arjun@visitor.io").orElseThrow();
        assertTrue(savedUser.getPasswordHash().startsWith("$2"));
        assertTrue(passwordEncoder.matches("Pass@2026!", savedUser.getPasswordHash()));

        // Wrong password rejected with 401
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginRequest("arjun@visitor.io", "WrongPass"))))
                .andExpect(status().isUnauthorized());

        // Login succeeds and returns fresh tokens
        String loginJson = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginRequest("arjun@visitor.io", "Pass@2026!"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.email", is("arjun@visitor.io")))
                .andReturn().getResponse().getContentAsString();

        JsonNode loginNode = objectMapper.readTree(loginJson);
        String accessToken = loginNode.get("accessToken").asText();
        String refreshToken = loginNode.get("refreshToken").asText();

        // /me requires auth
        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role", is("VISITOR")));

        // Refresh rotates token and invalidates the old refresh token
        String refreshJson = mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RefreshTokenRequest(refreshToken))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.refreshToken", not(refreshToken)))
                .andReturn().getResponse().getContentAsString();

        String rotatedRefresh = objectMapper.readTree(refreshJson).get("refreshToken").asText();
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RefreshTokenRequest(refreshToken))))
                .andExpect(status().isUnauthorized());

        // Logout revokes the rotated refresh token
        mockMvc.perform(post("/api/v1/auth/logout")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RefreshTokenRequest(rotatedRefresh))))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RefreshTokenRequest(rotatedRefresh))))
                .andExpect(status().isUnauthorized());
        assertTrue(registerJson.contains("accessToken"));
    }

    @Test
    void shouldEnforceAdminOnlyUserManagementAndRolePermissions() throws Exception {
        // Login as Admin
        String adminLogin = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginRequest("admin@vms.local", adminSeedPass))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String adminToken = objectMapper.readTree(adminLogin).get("accessToken").asText();

        // Admin creates HOST and SECURITY staff users
        String hostJson = mockMvc.perform(post("/api/v1/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateStaffUserRequest(
                                "Priya Host", "host@vms.local", "HostPass#2026", "9876543212", UserRole.HOST))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role", is("HOST")))
                .andReturn().getResponse().getContentAsString();
        long hostId = objectMapper.readTree(hostJson).get("id").asLong();

        mockMvc.perform(post("/api/v1/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateStaffUserRequest(
                                "Vikram Security", "sec@vms.local", "SecPass#2026", "9876543211", UserRole.SECURITY))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role", is("SECURITY")));

        mockMvc.perform(get("/api/v1/users")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)));

        // Non-admin (HOST) gets 403 Forbidden on /api/v1/users
        String hostLogin = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginRequest("host@vms.local", "HostPass#2026"))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String hostToken = objectMapper.readTree(hostLogin).get("accessToken").asText();

        mockMvc.perform(get("/api/v1/users")
                        .header("Authorization", "Bearer " + hostToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode", is("VMS-AUTH-403")));

        // Admin deactivates host -> login blocked
        mockMvc.perform(patch("/api/v1/users/{id}/status", hostId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateUserStatusRequest(false))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active", is(false)));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginRequest("host@vms.local", "HostPass#2026"))))
                .andExpect(status().isUnauthorized());
    }
}
