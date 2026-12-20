package com.example.attendance_service.exception;

import org.springframework.http.HttpStatus;

public class ServiceIndisponibleException extends BusinessException {
    public ServiceIndisponibleException(String message) {
        super(HttpStatus.BAD_GATEWAY, "SERVICE_INDISPONIBLE", message);
    }
}
