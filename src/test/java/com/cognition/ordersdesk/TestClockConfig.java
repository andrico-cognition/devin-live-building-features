package com.cognition.ordersdesk;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/** Freezes time for tests. Import it with {@code @Import(TestClockConfig.class)}. */
@TestConfiguration
public class TestClockConfig {

    public static final Instant NOW = Instant.parse("2026-03-10T09:30:00Z");

    @Bean
    @Primary
    public Clock testClock() {
        return Clock.fixed(NOW, ZoneOffset.UTC);
    }
}
