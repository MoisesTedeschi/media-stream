package com.personal.stream.application.auth;

import com.personal.stream.domain.model.User;
import com.personal.stream.domain.port.PasswordHasher;
import com.personal.stream.domain.port.UserRepository;
import io.micronaut.context.annotation.Value;
import io.micronaut.context.event.StartupEvent;
import io.micronaut.runtime.event.annotation.EventListener;
import jakarta.inject.Singleton;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;

/**
 * Creates an initial admin user on first startup when no users exist. The
 * credentials come from configuration (ADMIN_USERNAME / ADMIN_PASSWORD).
 */
@Singleton
public class EnsureAdminUser {

    private static final Logger LOG = LoggerFactory.getLogger(EnsureAdminUser.class);

    private final UserRepository userRepository;
    private final PasswordHasher passwordHasher;
    private final String adminUsername;
    private final String adminPassword;

    public EnsureAdminUser(UserRepository userRepository,
                           PasswordHasher passwordHasher,
                           @Value("${admin.username:admin}") String adminUsername,
                           @Value("${admin.password:}") String adminPassword) {
        this.userRepository = userRepository;
        this.passwordHasher = passwordHasher;
        this.adminUsername = adminUsername;
        this.adminPassword = adminPassword;
    }

    @EventListener
    public void onStartup(StartupEvent event) {
        if (userRepository.count() > 0) {
            return;
        }
        if (adminPassword == null || adminPassword.isBlank()) {
            LOG.warn("No user exists and admin.password is empty; initial admin creation skipped. "
                    + "Set ADMIN_PASSWORD to bootstrap the first user.");
            return;
        }
        User admin = new User(adminUsername, passwordHasher.hash(adminPassword), "ROLE_ADMIN", Instant.now());
        userRepository.save(admin);
        LOG.info("Created initial admin user '{}'", adminUsername);
    }
}
