package com.lifesync.exception;

import java.util.UUID;

public class NoHealthDataException extends RuntimeException {
    public NoHealthDataException(UUID userId) {
        super("No health data found for user: " + userId);
    }
}
