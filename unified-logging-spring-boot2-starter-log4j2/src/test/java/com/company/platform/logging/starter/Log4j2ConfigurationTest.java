package com.company.platform.logging.starter;

import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.config.Configurator;
import org.junit.jupiter.api.Test;

import java.net.URL;

import static org.junit.jupiter.api.Assertions.*;

class Log4j2ConfigurationTest {
    @Test
    void allConfigurationsLoad() throws Exception {
        System.setProperty("ULOG_LOG_BASE", "target/test-logs/log4j2");
        for (String mode : new String[]{"local", "console", "file", "both"}) {
            URL resource = getClass().getClassLoader().getResource("unified-logging/log4j2/" + mode + ".xml");
            assertNotNull(resource, mode);
            LoggerContext context = Configurator.initialize("test-" + mode, null, resource.toURI());
            assertNotNull(context);
            assertFalse(context.getConfiguration().getAppenders().isEmpty(), mode);
            context.stop();
        }
    }
}
