package com.hcl.vms.auth.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hcl.vms.auth.dto.AuthDtos.AuthTokenResponse;
import com.hcl.vms.auth.dto.AuthDtos.LoginRequest;
import com.hcl.vms.auth.dto.AuthDtos.RefreshTokenRequest;
import com.hcl.vms.auth.dto.AuthDtos.RegisterRequest;
import com.hcl.vms.auth.dto.AuthDtos.UserProfileResponse;
import com.hcl.vms.auth.exception.AuthExceptionHandler;
import com.hcl.vms.auth.security.JwtAuthenticationFilter;
import com.hcl.vms.auth.security.JwtTokenService;
import com.hcl.vms.auth.security.SecurityConfig;
import com.hcl.vms.auth.security.VmsUserPrincipal;
import com.hcl.vms.auth.service.AuthService;
import com.hcl.vms.core.enums.UserRole;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@ActiveProfiles("test")
@Import({SecurityConfig.class, AuthExceptionHandler.class, JwtAuthenticationFilter.class})
class AuthControllerWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AuthService authService;

    @MockBean
    private JwtTokenService jwtTokenService;

    @Test
    void shouldReturnCreatedOnValidRegistrationAndBadRequestOnInvalidPayload() throws Exception {
        UserProfileResponse profile = new UserProfileResponse(
                10L, "Kiran Rao", "kiran.rao@partner.io", "9876501234",
                UserRole.VISITOR, true, LocalDateTime.now());
        AuthTokenResponse tokenResponse = new AuthTokenResponse(
                "Bearer", "jwt.access.token", "refresh-123", 900L, profile);
        when(authService.registerVisitor(any(RegisterRequest.class))).thenReturn(tokenResponse);

        RegisterRequest valid = new RegisterRequest(
                "Kiran Rao", "kiran.rao@partner.io", "Passw0rd!23", "9876501234");

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(valid)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tokenType", is("Bearer")))
                .andExpect(jsonPath("$.accessToken", is("jwt.access.token")))
                .andExpect(jsonPath("$.user.email", is("kiran.rao@partner.io")))
                .andExpect(jsonPath("$.user.role", is("VISITOR")));

        RegisterRequest invalid = new RegisterRequest("", "not-an-email", "short", "bad");
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode", is("VMS-VALIDATION-400")));

        verify(authService, times(1)).registerVisitor(any(RegisterRequest.class));
    }

    @Test
    void shouldReturnTokensOnLoginAndRefreshAnd401OnBadCredentials() throws Exception {
        UserProfileResponse host = new UserProfileResponse(
                3L, "Priya Host", "host@vms.local", "9876500003",
                UserRole.HOST, true, LocalDateTime.now());
        when(authService.login(new LoginRequest("host@vms.local", "Passw0rd!23")))
                .thenReturn(new AuthTokenResponse("Bearer", "host.jwt", "host-refresh", 900L, host));
        when(authService.login(new LoginRequest("host@vms.local", "wrong-pass")))
                .thenThrow(new BadCredentialsException("Invalid email or password"));
        when(authService.refresh(new RefreshTokenRequest("host-refresh")))
                .thenReturn(new AuthTokenResponse("Bearer", "rotated.jwt", "rotated-refresh", 900L, host));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("host@vms.local", "Passw0rd!23"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken", is("host.jwt")))
                .andExpect(jsonPath("$.user.role", is("HOST")));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("host@vms.local", "wrong-pass"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode", is("VMS-AUTH-401")));

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RefreshTokenRequest("host-refresh"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.refreshToken", is("rotated-refresh")));
    }

    @Test
    void shouldRequireJwtForMeAndLogoutAndReturnProfileOrNoContentWhenAuthenticated() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode", is("VMS-AUTH-401")));

        Claims claims = Jwts.claims().subject("kiran.rao@partner.io").build();
        VmsUserPrincipal principal = new VmsUserPrincipal(
                7L, "Kiran Rao", "kiran.rao@partner.io", "", UserRole.VISITOR, true);
        UserProfileResponse profile = new UserProfileResponse(
                7L, "Kiran Rao", "kiran.rao@partner.io", "9876501234",
                UserRole.VISITOR, true, LocalDateTime.now());

        when(jwtTokenService.parseAndValidate("valid.jwt.token")).thenReturn(claims);
        when(jwtTokenService.toPrincipal(claims)).thenReturn(principal);
        when(authService.getProfile(7L)).thenReturn(profile);

        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer valid.jwt.token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(7)))
                .andExpect(jsonPath("$.email", is("kiran.rao@partner.io")));

        mockMvc.perform(post("/api/v1/auth/logout")
                        .header("Authorization", "Bearer valid.jwt.token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RefreshTokenRequest("refresh-123"))))
                .andExpect(status().isNoContent());

        verify(authService).logout(7L, "refresh-123");
    }
}
