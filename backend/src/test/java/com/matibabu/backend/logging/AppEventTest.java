package com.matibabu.backend.logging;

import com.matibabu.backend.logging.events.LoginEvent;
import com.matibabu.backend.logging.events.PatientEvent;
import com.matibabu.backend.logging.events.RegistrationEvent;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AppEventTest {

    private final List<AppEvent> events = Arrays.stream(
                    new AppEvent[][]{
                            LoginEvent.values(),
                            RegistrationEvent.values(),
                            PatientEvent.values()
                    }
            )
            .flatMap(Arrays::stream)
            .toList();

    @Test
    void shouldExposeNonBlankEventNamesAndMessages() {
        for (AppEvent event : events) {
            assertNotNull(event.getEventName());
            assertFalse(event.getEventName().isBlank());

            assertNotNull(event.getMessage());
            assertFalse(event.getMessage().isBlank());
        }
    }

    @Test
    void shouldHaveUniqueEventNames() {
        long uniqueNames = events.stream()
                .map(AppEvent::getEventName)
                .distinct()
                .count();

        assertEquals(events.size(), uniqueNames);
    }
}