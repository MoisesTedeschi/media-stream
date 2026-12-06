package com.personal.stream.infrastructure.security;

import com.personal.stream.domain.model.AuthenticatedUser;
import com.personal.stream.domain.port.Authenticator;
import com.personal.stream.domain.port.PasswordHasher;
import com.personal.stream.domain.port.UserRepository;
import jakarta.inject.Singleton;

import java.util.Optional;

/**
 * Database-backed {@link Authenticator}.
 */
@Singleton
public class DbAuthenticator implements Authenticator {

    private final UserRepository userRepository;
    private final PasswordHasher passwordHasher;

    public DbAuthenticator(UserRepository userRepository, PasswordHasher passwordHasher) {
        this.userRepository = userRepository;
        this.passwordHasher = passwordHasher;
    }

    @Override
    public Optional<AuthenticatedUser> authenticate(String username, String password) {
        return userRepository.findByUsername(username)
                .filter(user -> passwordHasher.matches(password, user.getPasswordHash()))
                .map(user -> new AuthenticatedUser(user.getId(), user.getUsername(), user.getRole()));
    }
}
