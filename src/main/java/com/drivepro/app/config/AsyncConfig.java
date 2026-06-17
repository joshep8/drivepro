package com.drivepro.app.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Habilita @Async (emails en background) y @Scheduled (recordatorios automáticos).
 */
@Configuration
@EnableAsync
@EnableScheduling
public class AsyncConfig {
}
