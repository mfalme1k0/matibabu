package com.matibabu.backend.logging;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.matibabu.backend.logging.events.LoginEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class ApplicationLoggerTest {

    private final ApplicationLogger applicationLogger = new ApplicationLogger();

    private Logger logger;
    private ListAppender<ILoggingEvent> appender;
    private Level originalLevel;
    private boolean originalAdditivity;

    @BeforeEach
    void setUp() {
        logger = (Logger) LoggerFactory.getLogger(ApplicationLogger.class);

        originalLevel = logger.getLevel();
        originalAdditivity = logger.isAdditive();

        appender = new ListAppender<>();
        appender.setContext(logger.getLoggerContext());
        appender.start();

        logger.setLevel(Level.TRACE);
        logger.setAdditive(false);
        logger.addAppender(appender);
    }

    @AfterEach
    void tearDown() {
        logger.detachAppender(appender);
        appender.stop();

        logger.setLevel(originalLevel);
        logger.setAdditive(originalAdditivity);
    }

    @ParameterizedTest
    @EnumSource(LogLevel.class)
    void shouldLogEventAtSpecifiedLevel(LogLevel logLevel) {
        applicationLogger.log(LoginEvent.LOGIN_SUCCESS, logLevel);

        assertEquals(1, appender.list.size());

        ILoggingEvent loggingEvent = appender.list.getFirst();

        assertEquals(toLogbackLevel(logLevel), loggingEvent.getLevel());
        assertEquals(
                LoginEvent.LOGIN_SUCCESS.getEventName(),
                getKeyValues(loggingEvent).get("event")
        );
        assertEquals(
                LoginEvent.LOGIN_SUCCESS.getMessage(),
                loggingEvent.getFormattedMessage()
        );
    }

    @Test
    void shouldLogEventWithoutAdditionalContext() {
        applicationLogger.log(LoginEvent.LOGIN_SUCCESS, LogLevel.INFO);

        assertEquals(1, appender.list.size());

        ILoggingEvent loggingEvent = appender.list.getFirst();
        Map<String, Object> keyValues = getKeyValues(loggingEvent);

        assertEquals(1, keyValues.size());
        assertTrue(keyValues.containsKey("event"));
        assertFalse(keyValues.containsKey("context.stage"));
        assertFalse(keyValues.containsKey("context.reason"));
        assertFalse(keyValues.containsKey("context.operation"));
    }

    @Test
    void shouldLogEventWhenContextIsExplicitlyNull() {
        assertDoesNotThrow(() ->
                applicationLogger.log(
                        LoginEvent.LOGIN_SUCCESS,
                        LogLevel.INFO,
                        null
                )
        );

        assertEquals(1, appender.list.size());

        ILoggingEvent loggingEvent = appender.list.getFirst();

        assertEquals(
                LoginEvent.LOGIN_SUCCESS.getEventName(),
                getKeyValues(loggingEvent).get("event")
        );
    }

    @Test
    void shouldLogEventWithAdditionalContext() {
        LogContext context = new LogContext()
                .add(LogContext.Key.STAGE, RegistrationStage.VALIDATION)
                .add(LogContext.Key.REASON, FailureReason.INVALID_INPUT);

        applicationLogger.log(
                LoginEvent.LOGIN_FAILED,
                LogLevel.WARN,
                context
        );

        assertEquals(1, appender.list.size());

        ILoggingEvent loggingEvent = appender.list.getFirst();
        Map<String, Object> keyValues = getKeyValues(loggingEvent);

        assertEquals(Level.WARN, loggingEvent.getLevel());
        assertEquals(
                LoginEvent.LOGIN_FAILED.getEventName(),
                keyValues.get("event")
        );
        assertEquals("validation", keyValues.get("context.stage"));
        assertEquals("invalid_input", keyValues.get("context.reason"));
        assertEquals(
                LoginEvent.LOGIN_FAILED.getMessage(),
                loggingEvent.getFormattedMessage()
        );
    }

    @Test
    void shouldNotLogContextWhenContextIsEmpty() {
        applicationLogger.log(
                LoginEvent.LOGIN_SUCCESS,
                LogLevel.INFO,
                new LogContext()
        );

        assertEquals(1, appender.list.size());

        Map<String, Object> keyValues = getKeyValues(appender.list.getFirst());

        assertEquals(1, keyValues.size());
        assertTrue(keyValues.containsKey("event"));
    }

    @Test
    void shouldThrowNullPointerExceptionWhenEventIsNullWithoutContext() {
        NullPointerException exception = assertThrows(
                NullPointerException.class,
                () -> applicationLogger.log(null, LogLevel.INFO)
        );

        assertEquals("Event cannot be null", exception.getMessage());
        assertTrue(appender.list.isEmpty());
    }

    @Test
    void shouldThrowNullPointerExceptionWhenLevelIsNullWithoutContext() {
        NullPointerException exception = assertThrows(
                NullPointerException.class,
                () -> applicationLogger.log(LoginEvent.LOGIN_SUCCESS, null)
        );

        assertEquals("Log level cannot be null", exception.getMessage());
        assertTrue(appender.list.isEmpty());
    }

    @Test
    void shouldThrowNullPointerExceptionWhenEventIsNullWithContext() {
        LogContext context = new LogContext()
                .add(LogContext.Key.STAGE, RegistrationStage.VALIDATION);

        NullPointerException exception = assertThrows(
                NullPointerException.class,
                () -> applicationLogger.log(null, LogLevel.INFO, context)
        );

        assertEquals("Event cannot be null", exception.getMessage());
        assertTrue(appender.list.isEmpty());
    }

    @Test
    void shouldThrowNullPointerExceptionWhenLevelIsNullWithContext() {
        LogContext context = new LogContext()
                .add(LogContext.Key.STAGE, RegistrationStage.VALIDATION);

        NullPointerException exception = assertThrows(
                NullPointerException.class,
                () -> applicationLogger.log(LoginEvent.LOGIN_SUCCESS, null, context)
        );

        assertEquals("Log level cannot be null", exception.getMessage());
        assertTrue(appender.list.isEmpty());
    }

    private Map<String, Object> getKeyValues(ILoggingEvent loggingEvent) {
        return loggingEvent.getKeyValuePairs()
                .stream()
                .collect(Collectors.toMap(
                        pair -> pair.key,
                        pair -> pair.value
                ));
    }

    private Level toLogbackLevel(LogLevel logLevel) {
        return switch (logLevel) {
            case TRACE -> Level.TRACE;
            case DEBUG -> Level.DEBUG;
            case INFO -> Level.INFO;
            case WARN -> Level.WARN;
            case ERROR -> Level.ERROR;
        };
    }

    private enum RegistrationStage {
        VALIDATION
    }

    private enum FailureReason {
        INVALID_INPUT
    }
}