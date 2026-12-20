package com.example.attendance_service.exception;

import org.springframework.http.HttpStatus;

public class NotFoundException extends BusinessException {
    public NotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, "RESSOURCE_INTROUVABLE", message);
    }
}
