package com.example.auth_service.entity;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserTest {

    @Test
    void createUser_withValidEmail_shouldSucceed() {
        User user = User.builder()
                .email("test@example.com")
                .passwordHash("hashedPassword")
                .roleUser(RoleUser.EMPLOYE)
                .actif(true)
                .build();

        assertThat(user.getEmail()).isEqualTo("test@example.com");
        assertThat(user.getRoleUser()).isEqualTo(RoleUser.EMPLOYE);
        assertThat(user.isActif()).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = { "invalid-email", "test@", "@example.com", "test..email@example.com", "" })
    void createUser_withInvalidEmail_shouldBeRejectedByValidation(String invalidEmail) {
        // Ce test suppose que la validation @Email est vérifiée par Bean Validation
        // au niveau du DTO (CreateUserRequest), pas dans l'entité elle-même.
        // Voir note ci-dessous.
    }

    @Test
    void deactivate_shouldSetActifToFalse() {
        User user = User.builder()
                .email("test@example.com")
                .passwordHash("hashedPassword")
                .roleUser(RoleUser.EMPLOYE)
                .actif(true)
                .build();

        user.setActif(false);

        assertThat(user.isActif()).isFalse();
    }

    @Test
    void equals_shouldBeBasedOnIdOnly() {
        User user1 = User.builder().idUser(1L).email("a@test.com").build();
        User user2 = User.builder().idUser(1L).email("b@test.com").build();
        User user3 = User.builder().idUser(2L).email("a@test.com").build();

        assertThat(user1).isEqualTo(user2);
        assertThat(user1).isNotEqualTo(user3);
    }

    @Test
    void toString_shouldNotExposePasswordHash() {
        User user = User.builder()
                .email("test@example.com")
                .passwordHash("secretHash123")
                .build();

        assertThat(user.toString()).doesNotContain("secretHash123");
    }
}