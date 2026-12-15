package com.hcl.vms.visitor.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hcl.vms.visitor.exception.ApiErrorResponse;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class VisitorSecurityConfig {

    private final VisitorJwtAuthenticationFilter jwtFilter;
    private final ObjectMapper objectMapper;

    public VisitorSecurityConfig(VisitorJwtAuthenticationFilter jwtFilter, ObjectMapper objectMapper) {
        this.jwtFilter = jwtFilter;
        this.objectMapper = objectMapper;
    }

    @Bean
    public SecurityFilterChain visitorSecurityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((req, res, authEx) ->
                                writeError(res, HttpServletResponse.SC_UNAUTHORIZED, "VMS-AUTH-401",
                                        "Authentication required", req.getRequestURI()))
                        .accessDeniedHandler((req, res, deniedEx) ->
                                writeError(res, HttpServletResponse.SC_FORBIDDEN, "VMS-AUTH-403",
                                        "Insufficient role permissions", req.getRequestURI())))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/api/v1/visitors/health",
                                "/actuator/health",
                                "/v3/api-docs/**",
                                "/swagger-ui/**",
                                "/swagger-ui.html").permitAll()
                        .anyRequest().authenticated())
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    private void writeError(
            HttpServletResponse response,
            int status,
            String errorCode,
            String message,
            String path) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getWriter(), new ApiErrorResponse(
                Instant.now(), status, errorCode, message, path, List.of()));
    }
}
