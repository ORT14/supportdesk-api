package com.ort14.supportdesk.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Configuración de los tokens JWT. El secreto llega por la variable de entorno JWT_SECRET
 * y debe tener al menos 32 caracteres (256 bits) para firmar con HS256.
 */
@Validated
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(
        @NotBlank @Size(min = 32, message = "debe tener al menos 32 caracteres") String secret,
        @NotBlank String issuer,
        @NotNull Duration ttl) {
}
