package com.personal.stream.domain.model;

/**
 * Result of a successful credential check, without the password hash.
 */
public record AuthenticatedUser(Long id, String username, String role) {
}
