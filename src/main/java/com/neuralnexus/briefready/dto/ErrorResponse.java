package com.neuralnexus.briefready.dto;

import java.time.Instant;

public class ErrorResponse {

    private final String error;
    private final int status;
    private final Instant timestamp = Instant.now();

    public ErrorResponse(String error, int status) {
        this.error = error;
        this.status = status;
    }

    public String getError() {
        return error;
    }

    public int getStatus() {
        return status;
    }

    public Instant getTimestamp() {
        return timestamp;
    }
}
