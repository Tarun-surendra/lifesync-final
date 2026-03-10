package com.lifesync.exception;

import java.util.UUID;

public class NoProductivityDataException extends RuntimeException {
    public NoProductivityDataException(UUID userId) {
        super("No productivity data found for user: " + userId);
    }
}
