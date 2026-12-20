package com.matibabu.backend.logging.events;

import com.matibabu.backend.logging.AppEvent;

public enum PatientEvent implements AppEvent {

    PATIENT_CREATED(
            "patient.created",
            "Patient record created successfully"
    ),
    PATIENT_UPDATED(
            "patient.updated",
            "Patient record updated successfully"
    ),
    PATIENT_DELETED(
            "patient.deleted",
            "Patient record deleted successfully"
    );

    private final String eventName;
    private final String message;

    PatientEvent(String eventName, String message) {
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