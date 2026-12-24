package com.matibabu.backend.logging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Objects;

@Component
public class ApplicationLogger {

    private static final Logger LOGGER = LoggerFactory.getLogger(ApplicationLogger.class);

    public void log(AppEvent event, LogLevel level) {
        Objects.requireNonNull(event, "Event cannot be null");
        Objects.requireNonNull(level, "Log level cannot be null");

        log(event, level, null);
    }

    public void log(AppEvent event, LogLevel level, LogContext context) {
        Objects.requireNonNull(event, "Event cannot be null");
        Objects.requireNonNull(level, "Log level cannot be null");

        var logBuilder = switch (level) {
            case TRACE -> LOGGER.atTrace();
            case DEBUG -> LOGGER.atDebug();
            case INFO -> LOGGER.atInfo();
            case WARN -> LOGGER.atWarn();
            case ERROR -> LOGGER.atError();
        };

        logBuilder = logBuilder.addKeyValue("event", event.getEventName());

        if (context != null) {
            for (Map.Entry<String, String> entry : context.getValues().entrySet()) {
                logBuilder = logBuilder.addKeyValue(
                        "context." + entry.getKey(),
                        entry.getValue()
                );
            }
        }

        logBuilder.log(event.getMessage());
    }
}