package com.matibabu.backend.logging;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class LogContextTest {

    @Test
    void shouldAddContextEntryWithLowercaseKeyAndValue() {
        LogContext context = new LogContext()
                .add(LogContext.Key.STAGE, RegistrationStage.VALIDATION);

        assertEquals(
                Map.of("stage", "validation"),
                context.getValues()
        );
    }

    @Test
    void shouldAddMultipleContextEntries() {
        LogContext context = new LogContext()
                .add(LogContext.Key.STAGE, RegistrationStage.VALIDATION)
                .add(LogContext.Key.REASON, FailureReason.INVALID_INPUT)
                .add(LogContext.Key.OPERATION, Operation.CREATE);

        assertEquals(3, context.getValues().size());
        assertEquals("validation", context.getValues().get("stage"));
        assertEquals("invalid_input", context.getValues().get("reason"));
        assertEquals("create", context.getValues().get("operation"));
    }

    @Test
    void shouldReturnSameContextInstanceWhenAddingEntry() {
        LogContext context = new LogContext();

        LogContext result = context.add(
                LogContext.Key.STAGE,
                RegistrationStage.VALIDATION
        );

        assertSame(context, result);
    }

    @Test
    void shouldThrowNullPointerExceptionWhenKeyIsNull() {
        NullPointerException exception = assertThrows(
                NullPointerException.class,
                () -> new LogContext().add(null, RegistrationStage.VALIDATION)
        );

        assertEquals("Context key cannot be null", exception.getMessage());
    }

    @Test
    void shouldThrowNullPointerExceptionWhenValueIsNull() {
        NullPointerException exception = assertThrows(
                NullPointerException.class,
                () -> new LogContext().add(LogContext.Key.STAGE, null)
        );

        assertEquals("Context value cannot be null", exception.getMessage());
    }

    @Test
    void shouldThrowIllegalArgumentExceptionWhenKeyAlreadyExists() {
        LogContext context = new LogContext()
                .add(LogContext.Key.STAGE, RegistrationStage.VALIDATION);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> context.add(LogContext.Key.STAGE, RegistrationStage.PROCESSING)
        );

        assertEquals("Context key already exists: stage", exception.getMessage());
    }

    @Test
    void shouldReturnImmutableCopyOfContextValues() {
        LogContext context = new LogContext()
                .add(LogContext.Key.STAGE, RegistrationStage.VALIDATION);

        Map<String, String> values = context.getValues();

        assertThrows(
                UnsupportedOperationException.class,
                () -> values.put("reason", "invalid_input")
        );

        assertEquals(1, context.getValues().size());
    }

    private enum RegistrationStage {
        VALIDATION,
        PROCESSING
    }

    private enum FailureReason {
        INVALID_INPUT
    }

    private enum Operation {
        CREATE
    }
}