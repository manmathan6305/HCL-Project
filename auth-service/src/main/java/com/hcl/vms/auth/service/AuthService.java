package com.hcl.vms.auth.service;

import com.hcl.vms.auth.dto.AuthDtos.AuthTokenResponse;
import com.hcl.vms.auth.dto.AuthDtos.CreateStaffUserRequest;
import com.hcl.vms.auth.dto.AuthDtos.LoginRequest;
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
import com.hcl.vms.auth.security.VmsUserPrincipal;
import com.hcl.vms.core.enums.UserRole;
import com.hcl.vms.core.exception.ResourceNotFoundException;
import com.hcl.vms.core.exception.UnauthorizedOperationException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class AuthService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final AppUserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenService jwtTokenService;

    public AuthService(
            AppUserRepository userRepository,
            RoleRepository roleRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtTokenService jwtTokenService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtTokenService = jwtTokenService;
    }

    /**
     * Public self-registration always assigns VISITOR role to prevent privilege escalation.
     */
    @Transactional
    public AuthTokenResponse registerVisitor(RegisterRequest request) {
        AppUserEntity saved = createUserEntity(
                request.fullName(),
                request.email(),
                request.password(),
                request.phone(),
                UserRole.VISITOR);
        return issueTokenBundle(saved);
    }

    @Transactional
    public AuthTokenResponse login(LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, request.password()));
        VmsUserPrincipal principal = (VmsUserPrincipal) authentication.getPrincipal();
        AppUserEntity user = userRepository.findById(principal.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("AppUser", principal.getUserId()));
        return issueTokenBundle(user);
    }

    @Transactional
    public AuthTokenResponse refresh(RefreshTokenRequest request) {
        String tokenHash = jwtTokenService.sha256Hex(request.refreshToken().trim());
        RefreshTokenEntity stored = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new BadCredentialsException("Invalid refresh token"));

        if (stored.isRevoked() || stored.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new BadCredentialsException("Refresh token expired or revoked");
        }
        AppUserEntity user = stored.getUser();
        if (!user.isActive()) {
            throw new DisabledException("User account is disabled");
        }

        // Rotate refresh token atomically
        stored.setRevoked(true);
        refreshTokenRepository.save(stored);
        return issueTokenBundle(user);
    }

    @Transactional
    public void logout(Long authenticatedUserId, String optionalRefreshToken) {
        if (optionalRefreshToken != null && !optionalRefreshToken.isBlank()) {
            String tokenHash = jwtTokenService.sha256Hex(optionalRefreshToken.trim());
            refreshTokenRepository.findByTokenHash(tokenHash).ifPresent(token -> {
                if (!token.getUser().getId().equals(authenticatedUserId)) {
                    throw new UnauthorizedOperationException("Cannot revoke another user's refresh token");
                }
                token.setRevoked(true);
                refreshTokenRepository.save(token);
            });
        } else {
            refreshTokenRepository.revokeAllByUserId(authenticatedUserId);
        }
    }

    public UserProfileResponse getProfile(Long userId) {
        AppUserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("AppUser", userId));
        return toProfileResponse(user);
    }

    @Transactional
    public UserProfileResponse createUserByAdmin(CreateStaffUserRequest request) {
        AppUserEntity saved = createUserEntity(
                request.fullName(),
                request.email(),
                request.password(),
                request.phone(),
                request.role());
        return toProfileResponse(saved);
    }

    public List<UserProfileResponse> listAllUsers() {
        return userRepository.findAll().stream()
                .map(this::toProfileResponse)
                .toList();
    }

    @Transactional
    public UserProfileResponse updateUserStatus(Long userId, boolean active) {
        AppUserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("AppUser", userId));
        user.setActive(active);
        AppUserEntity saved = userRepository.save(user);
        if (!active) {
            refreshTokenRepository.revokeAllByUserId(userId);
        }
        return toProfileResponse(saved);
    }

    private AppUserEntity createUserEntity(
            String fullName,
            String email,
            String rawPassword,
            String phone,
            UserRole roleName) {
        String normalizedEmail = email.trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new IllegalStateException("Account already exists with email: " + normalizedEmail);
        }
        RoleEntity role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new ResourceNotFoundException("Role", roleName.name()));

        AppUserEntity user = new AppUserEntity();
        user.setRole(role);
        user.setFullName(fullName.trim());
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setPhone(phone.trim());
        user.setActive(true);
        return userRepository.save(user);
    }

    private AuthTokenResponse issueTokenBundle(AppUserEntity user) {
        VmsUserPrincipal principal = new VmsUserPrincipal(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getPasswordHash(),
                user.getRole().getName(),
                user.isActive());

        String accessToken = jwtTokenService.generateAccessToken(principal);
        String rawRefreshToken = generateOpaqueRefreshToken();

        RefreshTokenEntity refreshEntity = new RefreshTokenEntity();
        refreshEntity.setUser(user);
        refreshEntity.setTokenHash(jwtTokenService.sha256Hex(rawRefreshToken));
        refreshEntity.setExpiresAt(LocalDateTime.now().plus(
                jwtTokenService.getRefreshExpirationMs(), ChronoUnit.MILLIS));
        refreshEntity.setRevoked(false);
        refreshTokenRepository.save(refreshEntity);

        return new AuthTokenResponse(
                "Bearer",
                accessToken,
                rawRefreshToken,
                jwtTokenService.getAccessExpirationSeconds(),
                toProfileResponse(user));
    }

    private String generateOpaqueRefreshToken() {
        byte[] bytes = new byte[48];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private UserProfileResponse toProfileResponse(AppUserEntity user) {
        return new UserProfileResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getRole().getName(),
                user.isActive(),
                user.getCreatedAt());
    }
}
