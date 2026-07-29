package com.company.platform.logging.boot2;

import com.company.platform.logging.AuditLogger;
import com.company.platform.logging.StructuredLoggerFactory;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

class UnifiedLoggingAutoConfigurationTest {
    private final ApplicationContextRunner runner = new ApplicationContextRunner()
        .withConfiguration(AutoConfigurations.of(UnifiedLoggingAutoConfiguration.class));

    @Test
    void registersCoreApisAndBindsSecurityLimits() {
        runner.withPropertyValues("company.logging.security.max-value-length=1024")
            .run(context -> {
                assertThat(context).hasSingleBean(StructuredLoggerFactory.class);
                assertThat(context).hasSingleBean(AuditLogger.class);
                assertThat(context.getBean(Boot2UnifiedLoggingProperties.class)
                    .getSecurity().getMaxValueLength()).isEqualTo(1024);
            });
    }
}
