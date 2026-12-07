package com.example.auth_service.exception;

public class EmployeAlreadyLinkedException extends RuntimeException {
    public EmployeAlreadyLinkedException(String message) {
        super(message);
    }
}
