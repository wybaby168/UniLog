package com.company.platform.logging.boot2;

import com.company.platform.logging.AccessLogger;
import com.company.platform.logging.AuditLogger;
import com.company.platform.logging.LogSanitizer;
import com.company.platform.logging.RequestIdGenerator;
import com.company.platform.logging.SecureRequestIdGenerator;
import com.company.platform.logging.StructuredLoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(Boot2UnifiedLoggingProperties.class)
public class UnifiedLoggingAutoConfiguration {
    @Bean
    @ConditionalOnMissingBean
    public LogSanitizer unifiedLogSanitizer(Boot2UnifiedLoggingProperties properties) {
        return new LogSanitizer(properties.getSecurity().getMaxValueLength(),
            properties.getSecurity().getMaxFieldCount());
    }

    @Bean
    @ConditionalOnMissingBean
    public StructuredLoggerFactory structuredLoggerFactory(LogSanitizer sanitizer) {
        return new StructuredLoggerFactory(sanitizer);
    }

    @Bean
    @ConditionalOnMissingBean
    public AuditLogger auditLogger(LogSanitizer sanitizer) {
        return new AuditLogger(sanitizer);
    }

    @Bean
    @ConditionalOnMissingBean
    public AccessLogger accessLogger(LogSanitizer sanitizer) {
        return new AccessLogger(sanitizer);
    }

    @Bean
    @ConditionalOnMissingBean
    public RequestIdGenerator requestIdGenerator() {
        return new SecureRequestIdGenerator();
    }
}
