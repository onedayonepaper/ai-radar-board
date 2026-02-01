package com.radarboard.domain.user;

import com.radarboard.domain.user.AuthService.*;
import com.radarboard.infrastructure.security.RateLimitService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final RateLimitService rateLimitService;

    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterDto request) {
        try {
            RegisterResponse response = authService.register(
                    new RegisterRequest(request.email(), request.password(), request.nickname())
            );
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (AuthException e) {
            return ResponseEntity.badRequest().body(new ErrorResponse(e.getMessage()));
        }
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(
            @Valid @RequestBody LoginDto request,
            HttpServletRequest httpRequest) {

        String clientIp = getClientIp(httpRequest);

        if (!rateLimitService.isLoginAllowed(clientIp)) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(new ErrorResponse("Too many login attempts. Please try again later."));
        }

        try {
            TokenPair tokens = authService.login(new LoginRequest(request.email(), request.password()));
            return ResponseEntity.ok(new TokenResponse(tokens.accessToken(), tokens.refreshToken()));
        } catch (AuthException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ErrorResponse(e.getMessage()));
        }
    }

    @PostMapping("/refresh")
    public ResponseEntity<?> refresh(@Valid @RequestBody RefreshDto request) {
        try {
            TokenPair tokens = authService.refresh(request.refreshToken());
            return ResponseEntity.ok(new TokenResponse(tokens.accessToken(), tokens.refreshToken()));
        } catch (AuthException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ErrorResponse(e.getMessage()));
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(@AuthenticationPrincipal Long userId) {
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ErrorResponse("Not authenticated"));
        }
        authService.logout(userId);
        return ResponseEntity.ok(new MessageResponse("Logged out successfully"));
    }

    @GetMapping("/me")
    public ResponseEntity<?> getCurrentUser(@AuthenticationPrincipal Long userId) {
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ErrorResponse("Not authenticated"));
        }
        try {
            User user = authService.getUserById(userId);
            return ResponseEntity.ok(new UserDto(user.getId(), user.getEmail(), user.getNickname()));
        } catch (AuthException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ErrorResponse(e.getMessage()));
        }
    }

    private String getClientIp(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    public record RegisterDto(
            @NotBlank @Email String email,
            @NotBlank @Size(min = 8, max = 100) String password,
            @Size(max = 100) String nickname
    ) {}

    public record LoginDto(
            @NotBlank @Email String email,
            @NotBlank String password
    ) {}

    public record RefreshDto(@NotBlank String refreshToken) {}

    public record TokenResponse(String accessToken, String refreshToken) {}
    public record UserDto(Long id, String email, String nickname) {}
    public record ErrorResponse(String error) {}
    public record MessageResponse(String message) {}
}
