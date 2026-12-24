package com.matibabu.backend.logging;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public final class LogContext {

    public enum Key {
        STAGE,
        REASON,
        OPERATION
    }

    private final Map<String, String> values = new LinkedHashMap<>();

    public LogContext add(Key key, Enum<?> value) {
        Objects.requireNonNull(key, "Context key cannot be null");
        Objects.requireNonNull(value, "Context value cannot be null");

        String contextKey = key.name().toLowerCase(Locale.ROOT);
        String contextValue = value.name().toLowerCase(Locale.ROOT);

        if (values.putIfAbsent(contextKey, contextValue) != null) {
            throw new IllegalArgumentException(
                    "Context key already exists: " + contextKey
            );
        }

        return this;
    }

    Map<String, String> getValues() {
        return Map.copyOf(values);
    }
}