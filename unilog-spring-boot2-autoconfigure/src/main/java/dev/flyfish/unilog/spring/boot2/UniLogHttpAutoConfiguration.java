/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.spring.boot2;

import dev.flyfish.unilog.api.AccessLogPublisher;
import dev.flyfish.unilog.http.AccessLogFailureHandler;
import dev.flyfish.unilog.http.ClientAddressResolver;
import dev.flyfish.unilog.security.RequestIdGenerator;
import javax.servlet.DispatcherType;
import javax.servlet.http.HttpServletRequest;
import org.springframework.boot.autoconfigure.AutoConfigureAfter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.filter.OncePerRequestFilter;

import java.util.EnumSet;

/**
 * Registers separate request-correlation and access-completion filters for Servlet applications.
 */
@Configuration(proxyBeanMethods = false)
@AutoConfigureAfter(UniLogAutoConfiguration.class)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnClass({OncePerRequestFilter.class, HttpServletRequest.class})
@ConditionalOnBean(AccessLogPublisher.class)
@ConditionalOnProperty(
    prefix = "flyfish.unilog.access",
    name = "enabled",
    havingValue = "true",
    matchIfMissing = true
)
public class UniLogHttpAutoConfiguration {
    @Bean
    @ConditionalOnMissingBean(name = "uniLogCorrelationFilterRegistration")
    public FilterRegistrationBean<UniLogCorrelationFilter> uniLogCorrelationFilterRegistration(
        RequestIdGenerator requestIdGenerator,
        UniLogProperties properties) {
        UniLogCorrelationFilter filter = new UniLogCorrelationFilter(
            requestIdGenerator,
            properties.getAccess()
        );
        FilterRegistrationBean<UniLogCorrelationFilter> registration =
            new FilterRegistrationBean<UniLogCorrelationFilter>();
        registration.setName("uniLogCorrelationFilter");
        registration.setFilter(filter);
        registration.setOrder(properties.getAccess().getFilterOrder());
        registration.setAsyncSupported(true);
        registration.setDispatcherTypes(EnumSet.of(
            DispatcherType.REQUEST,
            DispatcherType.ASYNC,
            DispatcherType.ERROR
        ));
        registration.addUrlPatterns("/*");
        return registration;
    }

    @Bean
    @ConditionalOnMissingBean(name = "uniLogAccessFilterRegistration")
    public FilterRegistrationBean<UniLogAccessFilter> uniLogAccessFilterRegistration(
        AccessLogPublisher accessLogPublisher,
        AccessLogFailureHandler failureHandler,
        RequestIdGenerator requestIdGenerator,
        ClientAddressResolver clientAddressResolver,
        UniLogProperties properties) {
        UniLogAccessFilter filter = new UniLogAccessFilter(
            accessLogPublisher,
            failureHandler,
            requestIdGenerator,
            clientAddressResolver,
            properties.getAccess()
        );
        FilterRegistrationBean<UniLogAccessFilter> registration =
            new FilterRegistrationBean<UniLogAccessFilter>();
        registration.setName("uniLogAccessFilter");
        registration.setFilter(filter);
        registration.setOrder(nextOrder(properties.getAccess().getFilterOrder()));
        registration.setAsyncSupported(true);
        registration.setDispatcherTypes(EnumSet.of(DispatcherType.REQUEST));
        registration.addUrlPatterns("/*");
        return registration;
    }

    private int nextOrder(int order) {
        return order == Integer.MAX_VALUE ? Integer.MAX_VALUE : order + 1;
    }
}
