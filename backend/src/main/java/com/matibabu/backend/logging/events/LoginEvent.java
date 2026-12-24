package com.matibabu.backend.logging.events;

import com.matibabu.backend.logging.AppEvent;

public enum LoginEvent implements AppEvent {

    LOGIN_SUCCESS(
            "authentication.login.success",
            "Clinician logged in successfully"
    ),
    LOGIN_FAILED(
            "authentication.login.failed",
            "Clinician login failed"
    ),
    LOGOUT_SUCCESS(
            "authentication.logout.success",
            "Clinician logged out successfully"
    ),
    LOGOUT_FAILED(
            "authentication.logout.failed",
            "Clinician logout failed"
    );

    private final String eventName;
    private final String message;

    LoginEvent(String eventName, String message) {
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