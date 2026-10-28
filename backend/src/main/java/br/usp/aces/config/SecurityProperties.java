package br.usp.aces.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "aces.security")
public record SecurityProperties(
        String jwtSecret,
        Duration tokenExpiration,
        String devAdminEmail,
        String devAdminPassword) {
}
