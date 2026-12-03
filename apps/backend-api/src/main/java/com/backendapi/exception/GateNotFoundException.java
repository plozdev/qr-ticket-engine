package com.backendapi.exception;

import org.springframework.http.HttpStatus;

public class GateNotFoundException extends AppException {
    public GateNotFoundException(String message) {
        super(message, HttpStatus.NOT_FOUND, "GATE_NOT_FOUND");
    }
}
