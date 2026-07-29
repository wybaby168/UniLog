/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.spring.boot2;

import dev.flyfish.unilog.bootstrap.LoggingBootstrap;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.Map;
/**
 * Applies early logging-system properties before Spring Boot initializes the logging backend.
 */

public final class UniLogEnvironmentPostProcessor implements EnvironmentPostProcessor, Ordered {
    private static final String SOURCE_NAME = "uniLogBootstrap";

    @Override
    public void postProcessEnvironment(final ConfigurableEnvironment environment, SpringApplication application) {
        LoggingBootstrap.Result result = LoggingBootstrap.resolve(new LoggingBootstrap.PropertyLookup() {
            @Override
            public String get(String key) {
                return environment.getProperty(key);
            }
        }, environment.getActiveProfiles(), application.getClassLoader());

        for (Map.Entry<String, String> entry : result.getSystemProperties().entrySet()) {
            if (!StringUtils.hasText(System.getProperty(entry.getKey()))) {
                System.setProperty(entry.getKey(), entry.getValue());
            }
        }

        Map<String, Object> values = new LinkedHashMap<String, Object>();
        boolean customConfiguration = StringUtils.hasText(environment.getProperty("logging.config"));
        if (result.isForceConfiguration() || !customConfiguration) {
            values.put("logging.config", result.getConfigurationLocation());
        }
        values.put("flyfish.unilog.effective-mode", result.getMode().name());
        values.put("flyfish.unilog.effective-backend", result.getBackend().name());
        if (result.getMode().isStructuredOutput()) {
            putDefault(values, environment, "spring.main.banner-mode", "off");
            putDefault(values, environment, "spring.output.ansi.enabled", "never");
        }
        environment.getPropertySources().addFirst(new MapPropertySource(SOURCE_NAME, values));
    }

    private void putDefault(Map<String, Object> values,
                            ConfigurableEnvironment environment,
                            String propertyName,
                            String defaultValue) {
        if (!StringUtils.hasText(environment.getProperty(propertyName))) {
            values.put(propertyName, defaultValue);
        }
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 20;
    }
}
