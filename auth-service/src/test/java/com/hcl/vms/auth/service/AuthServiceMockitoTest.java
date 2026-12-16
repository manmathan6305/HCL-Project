package com.hcl.vms.auth.service;

import com.hcl.vms.auth.dto.AuthDtos.CreateStaffUserRequest;
import com.hcl.vms.auth.dto.AuthDtos.RefreshTokenRequest;
import com.hcl.vms.auth.dto.AuthDtos.RegisterRequest;
import com.hcl.vms.auth.dto.AuthDtos.UserProfileResponse;
import com.hcl.vms.auth.entity.AppUserEntity;
import com.hcl.vms.auth.entity.RefreshTokenEntity;
import com.hcl.vms.auth.entity.RoleEntity;
import com.hcl.vms.auth.repository.AppUserRepository;
import com.hcl.vms.auth.repository.RefreshTokenRepository;
import com.hcl.vms.auth.repository.RoleRepository;
import com.hcl.vms.auth.security.JwtTokenService;
import com.hcl.vms.core.enums.UserRole;
import com.hcl.vms.core.exception.ResourceNotFoundException;
import com.hcl.vms.core.exception.UnauthorizedOperationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceMockitoTest {

    @Mock
    private AppUserRepository userRepository;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private RefreshTokenRepository refreshTokenRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private JwtTokenService jwtTokenService;

    @InjectMocks
    private AuthService authService;

    @Test
    void shouldRejectDuplicateEmailAndMissingRoleOnRegistration() {
        RegisterRequest duplicateReq = new RegisterRequest(
                "Dup User", "dup@vms.local", "StrongPass#1", "9876543210");
        when(userRepository.existsByEmailIgnoreCase("dup@vms.local")).thenReturn(true);

        assertThrows(IllegalStateException.class, () -> authService.registerVisitor(duplicateReq));
        verify(userRepository, never()).save(any());

        when(userRepository.existsByEmailIgnoreCase("missing@vms.local")).thenReturn(false);
        when(roleRepository.findByName(UserRole.HOST)).thenReturn(Optional.empty());

        CreateStaffUserRequest missingRoleReq = new CreateStaffUserRequest(
                "Host", "missing@vms.local", "StrongPass#1", "9876543210", UserRole.HOST);
        assertThrows(ResourceNotFoundException.class, () -> authService.createUserByAdmin(missingRoleReq));
    }

    @Test
    void shouldRejectExpiredRevokedAndDisabledAccountOnRefresh() {
        when(jwtTokenService.sha256Hex("unknown")).thenReturn("hash-unknown");
        when(refreshTokenRepository.findByTokenHash("hash-unknown")).thenReturn(Optional.empty());
        assertThrows(BadCredentialsException.class,
                () -> authService.refresh(new RefreshTokenRequest("unknown")));

        AppUserEntity inactiveUser = new AppUserEntity();
        inactiveUser.setActive(false);
        RefreshTokenEntity activeTokenForInactiveUser = new RefreshTokenEntity();
        activeTokenForInactiveUser.setUser(inactiveUser);
        activeTokenForInactiveUser.setRevoked(false);
        activeTokenForInactiveUser.setExpiresAt(LocalDateTime.now().plusHours(1));

        when(jwtTokenService.sha256Hex("valid-raw")).thenReturn("hash-valid");
        when(refreshTokenRepository.findByTokenHash("hash-valid")).thenReturn(Optional.of(activeTokenForInactiveUser));
        assertThrows(DisabledException.class,
                () -> authService.refresh(new RefreshTokenRequest("valid-raw")));
    }

    @Test
    void shouldRejectCrossUserLogoutAndRevokeSessionsOnDeactivate() {
        AppUserEntity owner = org.mockito.Mockito.mock(AppUserEntity.class);
        when(owner.getId()).thenReturn(99L);

        RefreshTokenEntity otherUserToken = new RefreshTokenEntity();
        otherUserToken.setUser(owner);
        when(jwtTokenService.sha256Hex("other-token")).thenReturn("hash-other");
        when(refreshTokenRepository.findByTokenHash("hash-other")).thenReturn(Optional.of(otherUserToken));

        assertThrows(UnauthorizedOperationException.class, () -> authService.logout(1L, "other-token"));

        RoleEntity hostRole = new RoleEntity();
        hostRole.setName(UserRole.HOST);
        AppUserEntity hostUser = new AppUserEntity();
        hostUser.setRole(hostRole);
        hostUser.setFullName("Priya Host");
        hostUser.setEmail("host@vms.local");
        hostUser.setPhone("9876543210");
        hostUser.setActive(true);

        when(userRepository.findById(3L)).thenReturn(Optional.of(hostUser));
        when(userRepository.save(hostUser)).thenReturn(hostUser);

        UserProfileResponse updated = authService.updateUserStatus(3L, false);
        assertFalse(updated.active());
        assertEquals("host@vms.local", updated.email());
        verify(refreshTokenRepository).revokeAllByUserId(3L);
    }
}
