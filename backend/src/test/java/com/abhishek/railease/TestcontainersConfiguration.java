package com.abhishek.railease;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.testcontainers.containers.PostgreSQLContainer;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

/**
 * Test-only beans.
 *
 * @ServiceConnection: Spring Boot reads the container's random host/port/user/password
 * and points spring.datasource.* at it automatically — no properties to write.
 * The container starts once and is shared by every test class (Spring caches the context).
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    /** "Today" in every test is 1 July 2026 (IST), so date rules are deterministic. */
    public static final Instant FIXED_NOW = Instant.parse("2026-07-01T04:30:00Z");

    @Bean
    @ServiceConnection
    PostgreSQLContainer<?> postgresContainer() {
        return new PostgreSQLContainer<>("postgres:16");
    }

    @Bean
    @Primary
    Clock fixedClock() {
        return Clock.fixed(FIXED_NOW, ZoneId.of("Asia/Kolkata"));
    }
}
