package com.example.attendance_service.exception;

import org.springframework.http.HttpStatus;

public class BadRequestException extends BusinessException {
    public BadRequestException(String message) {
        super(HttpStatus.BAD_REQUEST, "DONNEES_INVALIDES", message);
    }
}
