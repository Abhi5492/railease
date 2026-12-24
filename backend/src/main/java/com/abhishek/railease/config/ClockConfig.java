package com.abhishek.railease.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

/**
 * One Clock bean for the whole app. Code asks for LocalDate.now(clock) instead of
 * LocalDate.now(), so tests can swap in a fixed clock and "today" never drifts.
 * Indian Railways runs on IST, so that's the business time zone.
 */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock() {
        return Clock.system(ZoneId.of("Asia/Kolkata"));
    }
}
