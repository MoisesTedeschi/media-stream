package com.personal.stream.infrastructure.security;

import com.personal.stream.domain.model.AuthenticatedUser;
import com.personal.stream.domain.model.User;
import com.personal.stream.domain.port.PasswordHasher;
import com.personal.stream.domain.port.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DbAuthenticatorTest {

    private UserRepository userRepository;
    private PasswordHasher passwordHasher;
    private DbAuthenticator authenticator;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        passwordHasher = mock(PasswordHasher.class);
        authenticator = new DbAuthenticator(userRepository, passwordHasher);
    }

    @Test
    void returnsAuthenticatedUserOnValidCredentials() {
        User user = new User("alice", "hash", "ROLE_ADMIN", Instant.now());
        user.setId(42L);
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(user));
        when(passwordHasher.matches("pw", "hash")).thenReturn(true);

        Optional<AuthenticatedUser> result = authenticator.authenticate("alice", "pw");

        assertTrue(result.isPresent());
        assertEquals(42L, result.get().id());
        assertEquals("alice", result.get().username());
        assertEquals("ROLE_ADMIN", result.get().role());
    }

    @Test
    void returnsEmptyOnUnknownUser() {
        when(userRepository.findByUsername("ghost")).thenReturn(Optional.empty());

        assertTrue(authenticator.authenticate("ghost", "pw").isEmpty());
        verify(passwordHasher, never()).matches(any(), any());
    }

    @Test
    void returnsEmptyOnWrongPassword() {
        User user = new User("alice", "hash", "ROLE_ADMIN", Instant.now());
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(user));
        when(passwordHasher.matches("wrong", "hash")).thenReturn(false);

        assertTrue(authenticator.authenticate("alice", "wrong").isEmpty());
    }
}
