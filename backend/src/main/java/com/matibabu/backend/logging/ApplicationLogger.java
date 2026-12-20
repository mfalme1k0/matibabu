package com.matibabu.backend.logging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Objects;

@Component
public class ApplicationLogger {

    private static final Logger LOGGER = LoggerFactory.getLogger(ApplicationLogger.class);

    public void logEvent(AppEvent event) {
        Objects.requireNonNull(event, "Event cannot be null");

        LOGGER.atInfo()
                .addKeyValue("event", event.getEventName())
                .log(event.getMessage());
    }

    public void logEvent(AppEvent event, Map<String, ?> context) {
        Objects.requireNonNull(event, "Event cannot be null");
        Objects.requireNonNull(context, "Context cannot be null");

        var logBuilder = LOGGER.atInfo()
                .addKeyValue("event", event.getEventName());

        for (Map.Entry<String, ?> entry : context.entrySet()) {
            logBuilder = logBuilder.addKeyValue(
                    "context." + entry.getKey(),
                    entry.getValue()
            );
        }

        logBuilder.log(event.getMessage());
    }

    public void logFailure(AppEvent event) {
        Objects.requireNonNull(event, "Event cannot be null");

        LOGGER.atError()
                .addKeyValue("event", event.getEventName())
                .log(event.getMessage());
    }

    public void logFailure(AppEvent event, Map<String, ?> context) {
        Objects.requireNonNull(event, "Event cannot be null");
        Objects.requireNonNull(context, "Context cannot be null");

        var logBuilder = LOGGER.atError()
                .addKeyValue("event", event.getEventName());

        for (Map.Entry<String, ?> entry : context.entrySet()) {
            logBuilder = logBuilder.addKeyValue(
                    "context." + entry.getKey(),
                    entry.getValue()
            );
        }

        logBuilder.log(event.getMessage());
    }
}