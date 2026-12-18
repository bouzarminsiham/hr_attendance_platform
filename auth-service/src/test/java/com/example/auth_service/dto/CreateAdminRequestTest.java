package com.example.auth_service.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class CreateAdminRequestTest {

    private static final Validator validator;

    static {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            validator = factory.getValidator();
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"invalid-email", "test@", "@example.com"})
    void invalidEmail_shouldFailValidation(String invalidEmail) {
        Set<ConstraintViolation<CreateAdminRequest>> violations =
                validator.validate(new CreateAdminRequest(invalidEmail, "password123"));

        assertThat(violations).isNotEmpty();
    }

    @Test
    void validRequest_shouldPassValidation() {
        assertThat(validator.validate(new CreateAdminRequest("test@example.com", "password123"))).isEmpty();
    }

    @Test
    void tooShortPassword_shouldFailValidation() {
        assertThat(validator.validate(new CreateAdminRequest("test@example.com", "short"))).isNotEmpty();
    }

    @Test
    void missingPassword_shouldFailValidation() {
        assertThat(validator.validate(new CreateAdminRequest("test@example.com", null))).isNotEmpty();
    }
}
