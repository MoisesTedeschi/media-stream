package com.personal.stream.domain.port;

import com.personal.stream.domain.model.AuthenticatedUser;

import java.util.Optional;

/**
 * Port for verifying credentials. Returns an authenticated user when the
 * username and password are valid, empty otherwise.
 */
public interface Authenticator {

    Optional<AuthenticatedUser> authenticate(String username, String password);
}
