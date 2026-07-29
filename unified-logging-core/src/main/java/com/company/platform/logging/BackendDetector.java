package com.company.platform.logging;

/** Fails fast when both logging implementations are present or the configured implementation is absent. */
public final class BackendDetector {
    private static final String LOGBACK_CLASS = "ch.qos.logback.classic.LoggerContext";
    private static final String LOG4J2_CLASS = "org.apache.logging.log4j.core.LoggerContext";

    private BackendDetector() {
    }

    public static LoggingBackend detect(LoggingBackend configured, ClassLoader classLoader) {
        LoggingBackend requested = configured == null ? LoggingBackend.AUTO : configured;
        ClassLoader loader = classLoader == null ? BackendDetector.class.getClassLoader() : classLoader;
        boolean logback = present(LOGBACK_CLASS, loader);
        boolean log4j2 = present(LOG4J2_CLASS, loader);

        if (requested == LoggingBackend.AUTO) {
            if (logback == log4j2) {
                throw new IllegalStateException(logback
                    ? "Both Logback and Log4j2 are present. Exclude one backend before startup."
                    : "No supported logging backend is present. Add one unified logging starter.");
            }
            return logback ? LoggingBackend.LOGBACK : LoggingBackend.LOG4J2;
        }
        if (requested == LoggingBackend.LOGBACK && !logback) {
            throw new IllegalStateException("company.logging.backend=logback but logback-classic is absent");
        }
        if (requested == LoggingBackend.LOG4J2 && !log4j2) {
            throw new IllegalStateException("company.logging.backend=log4j2 but log4j-core is absent");
        }
        if (requested == LoggingBackend.LOGBACK && log4j2) {
            throw new IllegalStateException("Log4j2 is also present; only one backend is allowed");
        }
        if (requested == LoggingBackend.LOG4J2 && logback) {
            throw new IllegalStateException("Logback is also present; exclude spring-boot-starter-logging");
        }
        return requested;
    }

    private static boolean present(String className, ClassLoader classLoader) {
        try {
            Class.forName(className, false, classLoader);
            return true;
        } catch (ClassNotFoundException ex) {
            return false;
        } catch (LinkageError ex) {
            return false;
        }
    }
}
