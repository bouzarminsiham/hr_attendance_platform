package com.example.auth_service.config;

import com.example.auth_service.exception.ApiError;
import com.example.auth_service.exception.EmailAlreadyExistsException;
import com.example.auth_service.exception.EmployeAlreadyLinkedException;
import com.example.auth_service.exception.InvalidCredentialsException;
import com.example.auth_service.exception.UserNotFoundException;
import io.jsonwebtoken.JwtException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<ApiError> handleInvalidCredentials(InvalidCredentialsException ex) {
        return build(HttpStatus.UNAUTHORIZED, "AUTH_INVALID_CREDENTIALS", ex.getMessage());
    }

    // token expiré, mal formé ou signature invalide (refresh / logout)
    @ExceptionHandler(JwtException.class)
    public ResponseEntity<ApiError> handleInvalidToken(JwtException ex) {
        return build(HttpStatus.UNAUTHORIZED, "AUTH_INVALID_TOKEN", "Token invalide ou expiré");
    }

    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<ApiError> handleUserNotFound(UserNotFoundException ex) {
        return build(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", ex.getMessage());
    }

    @ExceptionHandler(EmailAlreadyExistsException.class)
    public ResponseEntity<ApiError> handleEmailExists(EmailAlreadyExistsException ex) {
        return build(HttpStatus.CONFLICT, "EMAIL_ALREADY_EXISTS", ex.getMessage());
    }

    @ExceptionHandler(EmployeAlreadyLinkedException.class)
    public ResponseEntity<ApiError> handleEmployeLinked(EmployeAlreadyLinkedException ex) {
        return build(HttpStatus.CONFLICT, "EMPLOYE_ALREADY_LINKED", ex.getMessage());
    }

    private ResponseEntity<ApiError> build(HttpStatus status, String code, String message) {
        return ResponseEntity.status(status).body(new ApiError(code, message, Instant.now()));
    }
}
