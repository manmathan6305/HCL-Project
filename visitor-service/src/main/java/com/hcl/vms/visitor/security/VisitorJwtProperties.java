package com.hcl.vms.visitor.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "vms.jwt")
public record VisitorJwtProperties(String secret) {
}
