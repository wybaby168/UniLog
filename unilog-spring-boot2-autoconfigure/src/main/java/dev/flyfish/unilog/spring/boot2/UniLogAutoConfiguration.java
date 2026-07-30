/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.spring.boot2;

import dev.flyfish.unilog.api.AccessLogPublisher;
import dev.flyfish.unilog.api.AccessLogger;
import dev.flyfish.unilog.api.AppendOnlyAuditSink;
import dev.flyfish.unilog.api.AuditLogger;
import dev.flyfish.unilog.api.StructuredLoggerFactory;
import dev.flyfish.unilog.http.AccessLogFailureHandler;
import dev.flyfish.unilog.http.ClientAddressResolver;
import dev.flyfish.unilog.http.DirectClientAddressResolver;
import dev.flyfish.unilog.http.RateLimitedAccessLogFailureHandler;
import dev.flyfish.unilog.http.TrustedProxyClientAddressResolver;
import dev.flyfish.unilog.security.DefaultLogSanitizer;
import dev.flyfish.unilog.security.LogSanitizer;
import dev.flyfish.unilog.security.RequestIdGenerator;
import dev.flyfish.unilog.security.SecureRequestIdGenerator;
import org.springframework.context.annotation.Configuration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

import java.util.Optional;

/**
 * Registers backend-neutral UniLog API, security, and HTTP policy beans.
 *
 * <p>Every bean is replaceable through Spring's missing-bean semantics. This keeps the default
 * configuration production-safe while preserving explicit extension points for company-specific
 * request identifiers, sanitization, client-address resolution, and access-log delivery.</p>
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(UniLogProperties.class)
public class UniLogAutoConfiguration {
    @Bean
    @ConditionalOnMissingBean
    public LogSanitizer uniLogSanitizer(UniLogProperties properties) {
        return new DefaultLogSanitizer(
            properties.getSecurity().getMaxValueLength(),
            properties.getSecurity().getMaxFieldCount()
        );
    }

    @Bean
    @ConditionalOnMissingBean
    public StructuredLoggerFactory structuredLoggerFactory(LogSanitizer sanitizer) {
        return new StructuredLoggerFactory(sanitizer);
    }

    @Bean
    @ConditionalOnMissingBean
    public AuditLogger auditLogger(LogSanitizer sanitizer,
                                   Optional<AppendOnlyAuditSink> appendOnlySink) {
        return new AuditLogger(sanitizer, appendOnlySink.orElse(null));
    }

    @Bean
    @ConditionalOnMissingBean(AccessLogPublisher.class)
    public AccessLogger accessLogger(LogSanitizer sanitizer) {
        return new AccessLogger(sanitizer);
    }

    @Bean
    @ConditionalOnMissingBean
    public AccessLogFailureHandler accessLogFailureHandler() {
        return new RateLimitedAccessLogFailureHandler();
    }

    @Bean
    @ConditionalOnMissingBean
    public ClientAddressResolver clientAddressResolver(UniLogProperties properties) {
        if (!properties.getAccess().isTrustForwardedHeaders()) {
            return new DirectClientAddressResolver();
        }
        return new TrustedProxyClientAddressResolver(
            properties.getAccess().getTrustedProxyCidrs(),
            properties.getAccess().getMaxForwardedHeaderLength(),
            properties.getAccess().getMaxForwardedHops()
        );
    }

    @Bean
    @ConditionalOnMissingBean
    public RequestIdGenerator requestIdGenerator() {
        return new SecureRequestIdGenerator();
    }
}
