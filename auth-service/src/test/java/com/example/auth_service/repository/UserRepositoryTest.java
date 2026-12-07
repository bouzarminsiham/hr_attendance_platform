package com.example.auth_service.repository;

import com.example.auth_service.entity.RoleUser;
import com.example.auth_service.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Testcontainers
class UserRepositoryTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16-alpine");

    @Autowired
    private UserRepository userRepository;

    @Test
    void save_and_findByEmail_shouldReturnUser() {
        User user = User.builder()
                .email("integration@test.com")
                .passwordHash("hashedPassword")
                .roleUser(RoleUser.EMPLOYE)
                .actif(true)
                .build();

        userRepository.save(user);

        Optional<User> found = userRepository.findByEmail("integration@test.com");

        assertThat(found).isPresent();
        assertThat(found.get().getEmail()).isEqualTo("integration@test.com");
    }

    @Test
    void findByEmail_withNonExistentEmail_shouldReturnEmpty() {
        Optional<User> found = userRepository.findByEmail("nonexistent@test.com");

        assertThat(found).isEmpty();
    }

    @Test
    void existsByEmail_withExistingEmail_shouldReturnTrue() {
        User user = User.builder()
                .email("exists@test.com")
                .passwordHash("hashedPassword")
                .roleUser(RoleUser.EMPLOYE)
                .actif(true)
                .build();

        userRepository.save(user);

        boolean exists = userRepository.existsByEmail("exists@test.com");

        assertThat(exists).isTrue();
    }

    @Test
    void save_withDuplicateEmail_shouldThrowException() {
        User user1 = User.builder()
                .email("duplicate@test.com")
                .passwordHash("hash1")
                .roleUser(RoleUser.EMPLOYE)
                .actif(true)
                .build();

        User user2 = User.builder()
                .email("duplicate@test.com")
                .passwordHash("hash2")
                .roleUser(RoleUser.MANAGER)
                .actif(true)
                .build();

        userRepository.saveAndFlush(user1);

        assertThatThrownBy(() -> userRepository.saveAndFlush(user2))
                .isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
    }
}