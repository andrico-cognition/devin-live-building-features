package com.cognition.ordersdesk.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ClockConfig {

    /** The only source of "now". Inject this Clock; never call Instant.now() directly. */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
