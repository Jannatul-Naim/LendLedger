package com.lendledger.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * One shared {@link Clock} for "what day is today?".
 * Services ask this clock instead of calling LocalDate.now() directly, so tests
 * can pass a fixed clock and check date rules (overdue, reminders) reliably.
 */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
