package com.personal.stream.web.auth;

import com.personal.stream.domain.model.AuthenticatedUser;
import com.personal.stream.domain.port.Authenticator;
import io.micronaut.core.annotation.Introspected;
import io.micronaut.serde.annotation.Serdeable;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.MutableHttpResponse;
import io.micronaut.http.annotation.Body;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.Post;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.authentication.Authentication;
import io.micronaut.security.handlers.LoginHandler;
import io.micronaut.security.handlers.LogoutHandler;
import io.micronaut.security.rules.SecurityRule;
import jakarta.validation.Valid;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Session-based authentication endpoints. Login establishes a server-side
 * session (HttpOnly cookie); logout clears it.
 */
@Controller("/api/auth")
public class AuthController {

    private final Authenticator authenticator;
    private final LoginHandler<HttpRequest<?>, MutableHttpResponse<?>> loginHandler;
    private final LogoutHandler<HttpRequest<?>, MutableHttpResponse<?>> logoutHandler;

    public AuthController(Authenticator authenticator,
                          LoginHandler<HttpRequest<?>, MutableHttpResponse<?>> loginHandler,
                          LogoutHandler<HttpRequest<?>, MutableHttpResponse<?>> logoutHandler) {
        this.authenticator = authenticator;
        this.loginHandler = loginHandler;
        this.logoutHandler = logoutHandler;
    }

    @Post("/login")
    @Secured(SecurityRule.IS_ANONYMOUS)
    public MutableHttpResponse<?> login(@Body @Valid LoginRequest body, HttpRequest<?> request) {
        Optional<AuthenticatedUser> user = authenticator.authenticate(body.username(), body.password());
        if (user.isPresent()) {
            AuthenticatedUser u = user.get();
            Authentication authentication = Authentication.build(
                    u.username(),
                    List.of(u.role()),
                    Map.<String, Object>of("userId", u.id()));
            return loginHandler.loginSuccess(authentication, request);
        }
        return HttpResponse.unauthorized();
    }

    @Post("/logout")
    @Secured(SecurityRule.IS_AUTHENTICATED)
    public MutableHttpResponse<?> logout(HttpRequest<?> request) {
        return logoutHandler.logout(request);
    }

    @Get("/me")
    @Secured(SecurityRule.IS_AUTHENTICATED)
    public MeResponse me(Authentication authentication) {
        Long userId = Optional.ofNullable(authentication.getAttributes().get("userId"))
                .map(value -> ((Number) value).longValue())
                .orElse(null);
        return new MeResponse(authentication.getName(), authentication.getRoles(), userId);
    }

    @Introspected
    @Serdeable
    public record MeResponse(String username, Collection<String> roles, Long userId) {
    }
}
