package com.personal.stream.application.auth;

import com.personal.stream.domain.model.User;
import com.personal.stream.domain.port.PasswordHasher;
import com.personal.stream.domain.port.UserRepository;
import io.micronaut.context.event.StartupEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EnsureAdminUserTest {

    private UserRepository userRepository;
    private PasswordHasher passwordHasher;
    private StartupEvent startupEvent;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        passwordHasher = mock(PasswordHasher.class);
        startupEvent = mock(StartupEvent.class);
    }

    @Test
    void createsAdminWhenNoUsersAndPasswordSet() {
        when(userRepository.count()).thenReturn(0L);
        when(passwordHasher.hash("secret")).thenReturn("hashed");

        new EnsureAdminUser(userRepository, passwordHasher, "admin", "secret").onStartup(startupEvent);

        verify(passwordHasher).hash("secret");
        verify(userRepository).save(any(User.class));
    }

    @Test
    void skipsWhenUsersAlreadyExist() {
        when(userRepository.count()).thenReturn(1L);

        new EnsureAdminUser(userRepository, passwordHasher, "admin", "secret").onStartup(startupEvent);

        verify(userRepository, never()).save(any());
        verify(passwordHasher, never()).hash(anyString());
    }

    @Test
    void skipsWhenPasswordBlank() {
        when(userRepository.count()).thenReturn(0L);

        new EnsureAdminUser(userRepository, passwordHasher, "admin", "  ").onStartup(startupEvent);

        verify(userRepository, never()).save(any());
        verify(passwordHasher, never()).hash(anyString());
    }
}
