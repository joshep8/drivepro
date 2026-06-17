package com.drivepro.app.config;

import org.springframework.context.annotation.Configuration;

/**
 * En Spring Boot 3 + Thymeleaf 3.1, el dialecto Java8Time (#temporals)
 * se registra automáticamente. No se necesita ningún bean extra.
 */
@Configuration
public class ThymeleafConfig {
    // Vacío intencionalmente — Spring Boot autoconfigura Java8TimeDialect
}
