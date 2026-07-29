package com.company.platform.logging.starter;

import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.joran.JoranConfigurator;
import org.junit.jupiter.api.Test;

import java.net.URL;

import static org.junit.jupiter.api.Assertions.*;

class LogbackConfigurationTest {
    @Test
    void allConfigurationsLoad() throws Exception {
        System.setProperty("ULOG_LOG_BASE", "target/test-logs/logback");
        for (String mode : new String[]{"local", "console", "file", "both"}) {
            URL resource = getClass().getClassLoader().getResource("unified-logging/logback/" + mode + ".xml");
            assertNotNull(resource, mode);
            LoggerContext context = new LoggerContext();
            context.setName("test-" + mode);
            JoranConfigurator configurator = new JoranConfigurator();
            configurator.setContext(context);
            configurator.doConfigure(resource);
            assertTrue(context.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME).iteratorForAppenders().hasNext(), mode);
            context.stop();
        }
    }
}
