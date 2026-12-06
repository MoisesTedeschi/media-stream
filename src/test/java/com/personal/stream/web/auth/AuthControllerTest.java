package com.personal.stream.web.auth;

import com.personal.stream.domain.model.AuthenticatedUser;
import com.personal.stream.domain.port.Authenticator;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.MutableHttpResponse;
import io.micronaut.security.authentication.Authentication;
import io.micronaut.security.handlers.LoginHandler;
import io.micronaut.security.handlers.LogoutHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthControllerTest {

    private Authenticator authenticator;
    private LoginHandler<HttpRequest<?>, MutableHttpResponse<?>> loginHandler;
    private LogoutHandler<HttpRequest<?>, MutableHttpResponse<?>> logoutHandler;
    private AuthController controller;

    @SuppressWarnings("unchecked")
    @BeforeEach
    void setUp() {
        authenticator = mock(Authenticator.class);
        loginHandler = mock(LoginHandler.class);
        logoutHandler = mock(LogoutHandler.class);
        controller = new AuthController(authenticator, loginHandler, logoutHandler);
    }

    @Test
    void loginSuccessDelegatesToLoginHandler() {
        HttpRequest<?> request = HttpRequest.POST("/api/auth/login", "{}");
        when(authenticator.authenticate("admin", "pw"))
                .thenReturn(Optional.of(new AuthenticatedUser(1L, "admin", "ROLE_ADMIN")));
        when(loginHandler.loginSuccess(any(Authentication.class), eq(request)))
                .thenReturn(HttpResponse.ok());

        MutableHttpResponse<?> response = controller.login(new LoginRequest("admin", "pw"), request);

        assertEquals(HttpStatus.OK, response.getStatus());
        verify(loginHandler).loginSuccess(any(Authentication.class), eq(request));
    }

    @Test
    void loginFailureReturnsUnauthorized() {
        HttpRequest<?> request = HttpRequest.POST("/api/auth/login", "{}");
        when(authenticator.authenticate("admin", "bad")).thenReturn(Optional.empty());

        MutableHttpResponse<?> response = controller.login(new LoginRequest("admin", "bad"), request);

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatus());
        verify(loginHandler, never()).loginSuccess(any(), any());
    }

    @Test
    void logoutDelegatesToLogoutHandler() {
        HttpRequest<?> request = HttpRequest.POST("/api/auth/logout", "{}");
        when(logoutHandler.logout(request)).thenReturn(HttpResponse.ok());

        MutableHttpResponse<?> response = controller.logout(request);

        assertEquals(HttpStatus.OK, response.getStatus());
        verify(logoutHandler).logout(request);
    }

    @Test
    void meExtractsUsernameRolesAndUserId() {
        Authentication authentication = Authentication.build(
                "admin",
                List.of("ROLE_ADMIN"),
                Map.<String, Object>of("userId", 7L));

        AuthController.MeResponse me = controller.me(authentication);

        assertEquals("admin", me.username());
        assertTrue(me.roles().contains("ROLE_ADMIN"));
        assertEquals(1, me.roles().size());
        assertEquals(7L, me.userId());
    }
}
