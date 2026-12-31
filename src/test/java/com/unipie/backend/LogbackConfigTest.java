package com.unipie.backend;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.encoder.PatternLayoutEncoder;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.ConsoleAppender;
import ch.qos.logback.core.status.Status;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.logging.LogLevel;
import org.springframework.boot.logging.LoggingInitializationContext;
import org.springframework.boot.logging.logback.LogbackLoggingSystem;
import org.springframework.mock.env.MockEnvironment;

class LogbackConfigTest {

    private static final String CONFIG_LOCATION = "classpath:logback-spring.xml";
    private static final String APP_LOGGER = "com.unipie.backend";
    private static final String ROOT_LOGGER = "ROOT";
    private static final String CONSOLE_APPENDER = "CONSOLE";

    private final LogbackLoggingSystem loggingSystem =
            new LogbackLoggingSystem(Thread.currentThread().getContextClassLoader());

    @AfterEach
    void restoreDefaultLogging() {
        loggingSystem.cleanUp();
        loggingSystem.beforeInitialize();
        loggingSystem.initialize(new LoggingInitializationContext(new MockEnvironment()), null, null);
    }

    @Test
    void loadsDefaultProfileWithInfoLevelsAndColoredSeoulTimestamp() {
        assertProfileConfiguration(LogLevel.INFO, true);
    }

    @Test
    void enablesDebugLoggingForApplicationPackageInLocalProfile() {
        assertProfileConfiguration(LogLevel.DEBUG, true, "local");
    }

    @Test
    void loadsProdProfileWithInfoLevelsAndPlainSeoulTimestamp() {
        assertProfileConfiguration(LogLevel.INFO, false, "prod");
    }

    private void assertProfileConfiguration(LogLevel expectedAppLevel, boolean expectColor, String... profiles) {
        initializeWithProfiles(profiles);

        assertThat(loggingSystem.getLoggerConfiguration(ROOT_LOGGER).getEffectiveLevel())
                .isEqualTo(LogLevel.INFO);
        assertThat(loggingSystem.getLoggerConfiguration(APP_LOGGER).getEffectiveLevel())
                .isEqualTo(expectedAppLevel);
        String pattern = consoleEncoderPattern();
        assertThat(pattern).contains("Asia/Seoul").contains("%X{requestId:--}");
        if (expectColor) {
            assertThat(pattern).contains("%clr(");
        } else {
            assertThat(pattern).doesNotContain("%clr(");
        }
        assertThat(statusWarningsAndErrors()).isEmpty();
    }

    private void initializeWithProfiles(String... profiles) {
        loggingSystem.cleanUp();
        loggerContext().getStatusManager().clear();
        MockEnvironment environment = new MockEnvironment();
        if (profiles.length > 0) {
            environment.setActiveProfiles(profiles);
        }
        loggingSystem.beforeInitialize();
        loggingSystem.initialize(new LoggingInitializationContext(environment), CONFIG_LOCATION, null);
    }

    private String consoleEncoderPattern() {
        var appender = loggerContext().getLogger(Logger.ROOT_LOGGER_NAME).getAppender(CONSOLE_APPENDER);
        assertThat(appender).isInstanceOf(ConsoleAppender.class);
        ConsoleAppender<ILoggingEvent> consoleAppender = (ConsoleAppender<ILoggingEvent>) appender;
        assertThat(consoleAppender.getEncoder()).isInstanceOf(PatternLayoutEncoder.class);
        return ((PatternLayoutEncoder) consoleAppender.getEncoder()).getPattern();
    }

    private List<Status> statusWarningsAndErrors() {
        return loggerContext().getStatusManager().getCopyOfStatusList().stream()
                .filter(status -> status.getLevel() >= Status.WARN)
                .toList();
    }

    private LoggerContext loggerContext() {
        return (LoggerContext) LoggerFactory.getILoggerFactory();
    }
}
