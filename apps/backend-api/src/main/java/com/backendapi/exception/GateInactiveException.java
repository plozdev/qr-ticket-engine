package com.backendapi.exception;

import org.springframework.http.HttpStatus;

public class GateInactiveException extends AppException {
    public GateInactiveException(String message) {
        super(message, HttpStatus.BAD_REQUEST, "GATE_INACTIVE");
    }
}
