package com.personal.stream.domain.port;

/**
 * Port for one-way password hashing. The implementation is an infrastructure
 * detail (bcrypt) and is kept out of the domain.
 */
public interface PasswordHasher {

    String hash(String rawPassword);

    boolean matches(String rawPassword, String hashedPassword);
}
