package com.company.platform.logging.boot2;

import com.company.platform.logging.LoggingBootstrap;
import com.company.platform.logging.LoggingMode;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.Map;

public final class UnifiedLoggingEnvironmentPostProcessor implements EnvironmentPostProcessor, Ordered {
    private static final String SOURCE_NAME = "unifiedLoggingBootstrap";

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

        boolean customConfiguration = StringUtils.hasText(environment.getProperty("logging.config"));
        if (result.isForceConfiguration() || !customConfiguration) {
            Map<String, Object> values = new LinkedHashMap<String, Object>();
            values.put("logging.config", result.getConfigurationLocation());
            values.put("company.logging.effective-mode", result.getMode().name());
            values.put("company.logging.effective-backend", result.getBackend().name());
            if (result.getMode() != LoggingMode.LOCAL) {
                values.put("spring.main.banner-mode", "off");
            }
            environment.getPropertySources().addFirst(new MapPropertySource(SOURCE_NAME, values));
        }
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 20;
    }
}
