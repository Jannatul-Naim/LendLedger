package com.lendledger.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Turns on two Spring features:
 * <ul>
 *   <li>{@code @Scheduled} - the daily overdue / reminder jobs (scheduler package);</li>
 *   <li>{@code @Async} - background sending of browser push messages.</li>
 * </ul>
 */
@Configuration
@EnableScheduling
@EnableAsync
public class AsyncSchedulingConfig {
}
