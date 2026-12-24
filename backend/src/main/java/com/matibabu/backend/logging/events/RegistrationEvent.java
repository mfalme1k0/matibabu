package com.matibabu.backend.logging.events;

import com.matibabu.backend.logging.AppEvent;

public enum RegistrationEvent implements AppEvent {

    REGISTRATION_SUCCESS(
            "authentication.registration.success",
            "Clinician registration success"
    ),
    REGISTRATION_FAILED(
            "authentication.registration.failed",
            "Clinician registration failed"
    );

    private final String eventName;
    private final String message;

    RegistrationEvent(String eventName, String message) {
        this.eventName = eventName;
        this.message = message;
    }

    @Override
    public String getEventName() {
        return eventName;
    }

    @Override
    public String getMessage() {
        return message;
    }
}