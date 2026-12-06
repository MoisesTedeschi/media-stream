package com.personal.stream.infrastructure.security;

import at.favre.lib.crypto.bcrypt.BCrypt;
import com.personal.stream.domain.port.PasswordHasher;
import jakarta.inject.Singleton;

/**
 * bcrypt implementation of {@link PasswordHasher}. Cost factor 12 is a
 * reasonable default for a home server; raise it if the machine has spare CPU.
 */
@Singleton
public class BCryptPasswordHasher implements PasswordHasher {

    private static final int COST = 12;

    @Override
    public String hash(String rawPassword) {
        return BCrypt.withDefaults().hashToString(COST, rawPassword.toCharArray());
    }

    @Override
    public boolean matches(String rawPassword, String hashedPassword) {
        if (hashedPassword == null) {
            return false;
        }
        try {
            return BCrypt.verifyer()
                    .verify(rawPassword.toCharArray(), hashedPassword.toCharArray())
                    .verified;
        } catch (RuntimeException e) {
            // A malformed stored hash must not take down the login flow.
            return false;
        }
    }
}
