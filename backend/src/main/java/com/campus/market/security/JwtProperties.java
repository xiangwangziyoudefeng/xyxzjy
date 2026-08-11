package com.campus.market.security;

import lombok.Data;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Externalized JWT signing settings.
 */
@Data
@ConfigurationProperties(prefix = "security.jwt")
@Validated
public class JwtProperties {

    @NotBlank
    @Size(min = 32, message = "JWT secret must contain at least 32 characters")
    private String secret;
    @Min(value = 300, message = "JWT expiration must be at least 300 seconds")
    private long expirationSeconds;
    @Min(value = 3600, message = "JWT refresh expiration must be at least 3600 seconds")
    private long refreshExpirationSeconds = 604800;
}
