package com.example.auth_service.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import com.example.auth_service.entity.RoleUser;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class CreateUserRequestTest {

    private static final Validator validator;

    static {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            validator = factory.getValidator();
        }
    }

    @ParameterizedTest
    @ValueSource(strings = { "invalid-email", "test@", "@example.com" })
    void invalidEmail_shouldFailValidation(String invalidEmail) {
        CreateUserRequest request = new CreateUserRequest(invalidEmail, "password123", RoleUser.EMPLOYE, null);

        Set<ConstraintViolation<CreateUserRequest>> violations = validator.validate(request);

        assertThat(violations).isNotEmpty();
    }

    @Test
    void validEmail_shouldPassValidation() {
        CreateUserRequest request = new CreateUserRequest("test@example.com", "password123", RoleUser.EMPLOYE, null);

        Set<ConstraintViolation<CreateUserRequest>> violations = validator.validate(request);

        assertThat(violations).isEmpty();
    }

    @Test
    void tooShortPassword_shouldFailValidation() {
        CreateUserRequest request = new CreateUserRequest("test@example.com", "short", RoleUser.EMPLOYE, null);

        Set<ConstraintViolation<CreateUserRequest>> violations = validator.validate(request);

        assertThat(violations).isNotEmpty();
    }
}