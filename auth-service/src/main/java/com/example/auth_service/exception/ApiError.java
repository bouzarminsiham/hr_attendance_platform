package com.example.auth_service.exception;

import java.time.Instant;

public record ApiError(String code, String message, Instant timestamp) {}