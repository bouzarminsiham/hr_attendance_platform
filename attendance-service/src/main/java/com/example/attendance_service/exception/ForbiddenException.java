package com.example.attendance_service.exception;

import org.springframework.http.HttpStatus;

public class ForbiddenException extends BusinessException {
    public ForbiddenException(String message) {
        super(HttpStatus.FORBIDDEN, "ACTION_INTERDITE", message);
    }
}
