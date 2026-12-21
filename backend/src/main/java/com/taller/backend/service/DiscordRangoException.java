package com.taller.backend.service;

import org.springframework.http.HttpStatus;

public class DiscordRangoException extends RuntimeException {
    private final HttpStatus status;

    public DiscordRangoException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() { return status; }
}
