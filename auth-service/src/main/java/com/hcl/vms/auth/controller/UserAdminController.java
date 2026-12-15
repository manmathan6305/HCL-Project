package com.hcl.vms.auth.controller;

import com.hcl.vms.auth.dto.AuthDtos.CreateStaffUserRequest;
import com.hcl.vms.auth.dto.AuthDtos.UpdateUserStatusRequest;
import com.hcl.vms.auth.dto.AuthDtos.UserProfileResponse;
import com.hcl.vms.auth.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/users")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "User Administration", description = "Admin-only user and role management")
public class UserAdminController {

    private final AuthService authService;

    public UserAdminController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping
    @Operation(summary = "List all registered users (ADMIN only)")
    public ResponseEntity<List<UserProfileResponse>> listUsers() {
        return ResponseEntity.ok(authService.listAllUsers());
    }

    @PostMapping
    @Operation(summary = "Create an ADMIN, SECURITY, HOST, or VISITOR user (ADMIN only)")
    public ResponseEntity<UserProfileResponse> createUser(
            @Valid @RequestBody CreateStaffUserRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.createUserByAdmin(request));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Activate or deactivate a user account (ADMIN only)")
    public ResponseEntity<UserProfileResponse> updateUserStatus(
            @PathVariable("id") Long id,
            @Valid @RequestBody UpdateUserStatusRequest request) {
        return ResponseEntity.ok(authService.updateUserStatus(id, request.active()));
    }
}
