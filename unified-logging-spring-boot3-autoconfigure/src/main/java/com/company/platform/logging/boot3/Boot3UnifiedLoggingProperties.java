package com.company.platform.logging.boot3;

import com.company.platform.logging.LoggingSettings;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "company.logging")
public class Boot3UnifiedLoggingProperties extends LoggingSettings {
}
