/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.spring.boot2;

import dev.flyfish.unilog.api.UniLogIdentityProvider;
import dev.flyfish.unilog.http.AccessLogFailureHandler;
import dev.flyfish.unilog.http.ClientAddressResolver;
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
 * Activates authenticated business identity propagation when an application supplies a provider.
 */
@Configuration(proxyBeanMethods = false)
@AutoConfigureAfter(UniLogAutoConfiguration.class)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnClass({OncePerRequestFilter.class, HttpServletRequest.class})
@ConditionalOnBean(UniLogIdentityProvider.class)
@ConditionalOnProperty(
    prefix = "flyfish.unilog.identity",
    name = "enabled",
    havingValue = "true",
    matchIfMissing = true
)
public class UniLogIdentityAutoConfiguration {
    @Bean
    @ConditionalOnMissingBean(name = "uniLogIdentityFilterRegistration")
    public FilterRegistrationBean<UniLogIdentityFilter> uniLogIdentityFilterRegistration(
        UniLogIdentityProvider identityProvider,
        ClientAddressResolver clientAddressResolver,
        AccessLogFailureHandler failureHandler,
        UniLogProperties properties) {
        UniLogIdentityFilter filter = new UniLogIdentityFilter(
            identityProvider,
            clientAddressResolver,
            failureHandler
        );
        FilterRegistrationBean<UniLogIdentityFilter> registration =
            new FilterRegistrationBean<UniLogIdentityFilter>();
        registration.setName("uniLogIdentityFilter");
        registration.setFilter(filter);
        registration.setOrder(properties.getIdentity().getFilterOrder());
        registration.setAsyncSupported(true);
        registration.setDispatcherTypes(EnumSet.of(
            DispatcherType.REQUEST,
            DispatcherType.ASYNC,
            DispatcherType.ERROR
        ));
        registration.addUrlPatterns("/*");
        return registration;
    }
}
