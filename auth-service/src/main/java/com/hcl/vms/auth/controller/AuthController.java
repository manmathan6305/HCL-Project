package com.hcl.vms.auth.controller;

import com.hcl.vms.auth.dto.AuthDtos.AuthTokenResponse;
import com.hcl.vms.auth.dto.AuthDtos.LoginRequest;
import com.hcl.vms.auth.dto.AuthDtos.RefreshTokenRequest;
import com.hcl.vms.auth.dto.AuthDtos.RegisterRequest;
import com.hcl.vms.auth.dto.AuthDtos.UserProfileResponse;
import com.hcl.vms.auth.security.VmsUserPrincipal;
import com.hcl.vms.auth.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication", description = "Registration, login, JWT refresh, logout, and current profile")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @Operation(summary = "Register a new Visitor account")
    public ResponseEntity<AuthTokenResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.registerVisitor(request));
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate with email and password to obtain JWT + refresh token")
    public ResponseEntity<AuthTokenResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Rotate refresh token and issue a fresh JWT access token")
    public ResponseEntity<AuthTokenResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return ResponseEntity.ok(authService.refresh(request));
    }

    @PostMapping("/logout")
    @Operation(summary = "Revoke current refresh token or all active sessions for the signed-in user")
    public ResponseEntity<Void> logout(
            @AuthenticationPrincipal VmsUserPrincipal principal,
            @RequestBody(required = false) RefreshTokenRequest request) {
        String token = request != null ? request.refreshToken() : null;
        authService.logout(principal.getUserId(), token);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    @Operation(summary = "Get the currently authenticated user's profile")
    public ResponseEntity<UserProfileResponse> me(@AuthenticationPrincipal VmsUserPrincipal principal) {
        return ResponseEntity.ok(authService.getProfile(principal.getUserId()));
    }
}
