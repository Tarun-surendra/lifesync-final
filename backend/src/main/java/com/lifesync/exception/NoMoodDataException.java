package com.lifesync.exception;

import java.util.UUID;

public class NoMoodDataException extends RuntimeException {
    public NoMoodDataException(UUID userId) {
        super("No mood data found for user: " + userId);
    }
}
