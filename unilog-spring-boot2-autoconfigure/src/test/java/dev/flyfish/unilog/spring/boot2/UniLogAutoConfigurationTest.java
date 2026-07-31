/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.spring.boot2;

import dev.flyfish.unilog.api.AppendOnlyAuditSink;
import dev.flyfish.unilog.api.AccessLogEvent;
import dev.flyfish.unilog.api.AuditContext;
import dev.flyfish.unilog.api.AuditEvent;
import dev.flyfish.unilog.api.AuditLogger;
import dev.flyfish.unilog.api.AuditRecord;
import dev.flyfish.unilog.api.LogOutcome;
import dev.flyfish.unilog.api.StructuredLoggerFactory;
import dev.flyfish.unilog.api.UniLogIdentityContext;
import dev.flyfish.unilog.api.UniLogIdentityProvider;
import dev.flyfish.unilog.config.LoggingSettings;
import dev.flyfish.unilog.http.UniLogHttpAttributes;
import dev.flyfish.unilog.security.SecureRequestIdGenerator;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.security.Principal;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
/** Verifies that core UniLog beans and configuration properties are registered by auto-configuration. */

class UniLogAutoConfigurationTest {
    private final ApplicationContextRunner runner = new ApplicationContextRunner()
        .withConfiguration(AutoConfigurations.of(UniLogAutoConfiguration.class));

    @Test
    void registersCoreApisAndBindsSecurityLimits() {
        runner.withPropertyValues("flyfish.unilog.security.max-value-length=1024")
            .run(context -> {
                assertThat(context).hasSingleBean(StructuredLoggerFactory.class);
                assertThat(context).hasSingleBean(AuditLogger.class);
                assertThat(context.getBean(UniLogProperties.class)
                    .getSecurity().getMaxValueLength()).isEqualTo(1024);
            });
    }

    @Test
    void connectsUserProvidedAppendOnlyAuditSink() {
        AtomicReference<AuditRecord> captured = new AtomicReference<AuditRecord>();

        runner.withBean(AppendOnlyAuditSink.class, () -> captured::set)
            .run(context -> {
                AuditLogger auditLogger = context.getBean(AuditLogger.class);
                assertThat(auditLogger.isAppendOnlySinkConfigured()).isTrue();
                auditLogger.log(AuditEvent.builder("authentication.failed")
                    .category("authentication")
                    .type("denied")
                    .outcome(LogOutcome.FAILURE)
                    .actor("user", "U-100")
                    .description("Authentication failed")
                    .build());

                assertThat(captured.get()).isNotNull();
                assertThat(captured.get().asMap())
                    .containsEntry("event.action", "authentication.failed");
            });
    }

    @Test
    void carriesBoundAuditContextIntoCompletedAccessEvent() throws Exception {
        AtomicReference<AccessLogEvent> captured = new AtomicReference<AccessLogEvent>();
        UniLogAccessFilter filter = new UniLogAccessFilter(
            captured::set,
            (event, failure) -> {
                throw failure;
            },
            new SecureRequestIdGenerator(),
            (remote, forwarded, xForwardedFor) -> remote,
            new LoggingSettings.AccessSettings()
        );
        AuditContext auditContext = AuditContext.builder("user", "U-100")
            .sessionId("high-entropy-session-value")
            .build();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/42");
        request.setRemoteAddr("203.0.113.10");
        request.setAttribute(UniLogHttpAttributes.AUDIT_CONTEXT, auditContext);

        filter.doFilter(request, new MockHttpServletResponse(), (incoming, outgoing) -> {
        });

        assertThat(captured.get()).isNotNull();
        assertThat(captured.get().getClientAddress()).isEqualTo("203.0.113.10");
        assertThat(captured.get().getUserId()).isEqualTo("U-100");
        assertThat(captured.get().getSessionReference())
            .isEqualTo(auditContext.getSessionReference());
    }

    @Test
    void propagatesResolvedUserAndBusinessIdentityWithoutCapturingBodies() throws Exception {
        AtomicInteger resolutions = new AtomicInteger();
        AtomicReference<UniLogIdentityContext> input =
            new AtomicReference<UniLogIdentityContext>();
        UniLogIdentityFilter filter = new UniLogIdentityFilter(
            context -> {
                resolutions.incrementAndGet();
                input.set(context);
                return AuditContext.builder("user", "U-100")
                    .sourceAddress("192.0.2.1")
                    .field("business.tenant.id", "T-200")
                    .build();
            },
            (remote, forwarded, xForwardedFor) -> "203.0.113.10",
            (event, failure) -> {
                throw failure;
            }
        );
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/orders/42");
        request.setAttribute(UniLogHttpAttributes.REQUEST_ID, "request-12345678");
        request.setUserPrincipal(new Principal() {
            @Override
            public String getName() {
                return "authenticated-principal";
            }
        });

        filter.doFilter(request, new MockHttpServletResponse(), (incoming, outgoing) -> {
            assertThat(MDC.get("user.id")).isEqualTo("U-100");
            assertThat(MDC.get("business.tenant.id")).isEqualTo("T-200");
            assertThat(MDC.get("client.address")).isEqualTo("203.0.113.10");
        });
        filter.doFilter(request, new MockHttpServletResponse(), (incoming, outgoing) -> {
        });

        AuditContext resolved = (AuditContext) request.getAttribute(
            UniLogHttpAttributes.AUDIT_CONTEXT
        );
        assertThat(resolutions).hasValue(1);
        assertThat(input.get().getPrincipalName()).isEqualTo("authenticated-principal");
        assertThat(input.get().getPath()).isEqualTo("/orders/42");
        assertThat(resolved.getSourceAddress()).isEqualTo("203.0.113.10");
        assertThat(MDC.get("user.id")).isNull();
    }

    @Test
    void registersIdentityFilterOnlyWhenProviderExists() {
        new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(
                UniLogAutoConfiguration.class,
                UniLogIdentityAutoConfiguration.class
            ))
            .withBean(UniLogIdentityProvider.class,
                () -> context -> AuditContext.builder("user", "U-100").build())
            .run(context -> {
                assertThat(context).hasBean("uniLogIdentityFilterRegistration");
                FilterRegistrationBean<?> registration = context.getBean(
                    "uniLogIdentityFilterRegistration",
                    FilterRegistrationBean.class
                );
                assertThat(registration.getOrder())
                    .isEqualTo(LoggingSettings.IdentitySettings.DEFAULT_FILTER_ORDER);
            });
    }
}
