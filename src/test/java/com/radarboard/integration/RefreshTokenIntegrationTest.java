package com.radarboard.integration;

import com.radarboard.domain.user.*;
import com.radarboard.domain.user.AuthService.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("integration")
class RefreshTokenIntegrationTest {

    @Autowired
    private AuthService authService;

    @Autowired
    private UserRepository userRepository;

    // Generate unique email for each test to avoid conflicts
    private String uniqueEmail() {
        return "test_" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
    }

    @Test
    void shouldRegisterAndLoginSuccessfully() {
        // Given
        String email = uniqueEmail();
        String password = "password123";

        // When: Register
        RegisterResponse registerResponse = authService.register(
                new RegisterRequest(email, password, "TestUser")
        );

        // Then: Registration successful
        assertThat(registerResponse.id()).isNotNull();
        assertThat(registerResponse.email()).isEqualTo(email);

        // When: Login
        TokenPair tokens = authService.login(new LoginRequest(email, password));

        // Then: Login successful
        assertThat(tokens.accessToken()).isNotEmpty();
        assertThat(tokens.refreshToken()).isNotEmpty();
    }

    @Test
    void shouldRotateRefreshToken() throws InterruptedException {
        // Given: A registered and logged in user
        String email = uniqueEmail();
        String password = "password123";

        authService.register(new RegisterRequest(email, password, "RotateUser"));
        TokenPair initialTokens = authService.login(new LoginRequest(email, password));

        // Small delay to ensure different timestamp for new tokens
        Thread.sleep(1100);

        // When: Refresh token is used
        TokenPair newTokens = authService.refresh(initialTokens.refreshToken());

        // Then: Refresh tokens should be different (access token might be same within same second)
        assertThat(newTokens.refreshToken()).isNotEqualTo(initialTokens.refreshToken());

        // When: Old refresh token is used again
        // Then: Should fail
        try {
            authService.refresh(initialTokens.refreshToken());
            assertThat(true).as("Should have thrown exception").isFalse();
        } catch (AuthException e) {
            assertThat(e.getMessage()).contains("Invalid or expired");
        }
    }

    @Test
    void shouldRevokeTokenAfterUse() throws InterruptedException {
        // Given: A registered and logged in user
        String email = uniqueEmail();
        String password = "password123";

        authService.register(new RegisterRequest(email, password, "RevokeUser"));
        TokenPair tokens = authService.login(new LoginRequest(email, password));

        // When: Refresh token is used
        TokenPair newTokens = authService.refresh(tokens.refreshToken());
        assertThat(newTokens.refreshToken()).isNotNull();

        // Then: Original refresh token should no longer work
        try {
            authService.refresh(tokens.refreshToken());
            assertThat(true).as("Should have thrown exception for reused token").isFalse();
        } catch (AuthException e) {
            assertThat(e.getMessage()).contains("Invalid or expired");
        }

        // And: New refresh token should work
        Thread.sleep(1100); // Ensure different timestamp
        TokenPair newerTokens = authService.refresh(newTokens.refreshToken());
        assertThat(newerTokens.refreshToken()).isNotNull();
    }

    @Test
    void shouldLogoutAndInvalidateAllTokens() {
        // Given: A registered and logged in user with multiple sessions
        String email = uniqueEmail();
        String password = "password123";

        authService.register(new RegisterRequest(email, password, "LogoutUser"));
        TokenPair session1 = authService.login(new LoginRequest(email, password));
        TokenPair session2 = authService.login(new LoginRequest(email, password));

        User user = userRepository.findByEmail(email).orElseThrow();

        // When: Logout all sessions
        authService.logoutAll(user.getId());

        // Then: Both refresh tokens should be invalid
        try {
            authService.refresh(session1.refreshToken());
            assertThat(true).as("Session 1 should be invalid").isFalse();
        } catch (AuthException e) {
            assertThat(e.getMessage()).contains("Invalid or expired");
        }

        try {
            authService.refresh(session2.refreshToken());
            assertThat(true).as("Session 2 should be invalid").isFalse();
        } catch (AuthException e) {
            assertThat(e.getMessage()).contains("Invalid or expired");
        }
    }
}
