package com.matibabu.backend.logging;

public interface AppEvent {
    String getEventName();
    String getMessage();
}