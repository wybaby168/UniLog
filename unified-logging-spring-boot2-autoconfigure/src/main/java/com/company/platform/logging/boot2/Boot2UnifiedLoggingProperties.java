package com.company.platform.logging.boot2;

import com.company.platform.logging.LoggingSettings;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "company.logging")
public class Boot2UnifiedLoggingProperties extends LoggingSettings {
}
