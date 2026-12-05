package vn.iriaegis.auth;

import java.util.Map;
import java.util.UUID;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.ResponseEntity;
import vn.iriaegis.web.ApiError;

@RestController
@RequestMapping("/api/v1/auth")
class AuthController {
    private final Accounts accounts;
    private final Sessions sessions;
    private final BCryptPasswordEncoder passwords;
    private final PasswordChange passwordChange;
    private final AuthRateLimiter rateLimiter;
    private final String unusedPasswordHash;

    AuthController(Accounts accounts, Sessions sessions, BCryptPasswordEncoder passwords,
                   PasswordChange passwordChange, AuthRateLimiter rateLimiter) {
        this.accounts = accounts;
        this.sessions = sessions;
        this.passwords = passwords;
        this.passwordChange = passwordChange;
        this.rateLimiter = rateLimiter;
        this.unusedPasswordHash = passwords.encode(UUID.randomUUID().toString());
    }

    record LoginRequest(String email, String username, String adminId, String password) {
        @Override public String toString() { return "LoginRequest[redacted]"; }
    }

    record RefreshRequest(String refreshToken) {
        @Override public String toString() { return "RefreshRequest[redacted]"; }
    }

    @PostMapping("/login")
    Sessions.LoginTokens login(@RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        String id = firstPresent(request.email(), request.username(), request.adminId());
        if (id == null || request.password() == null || request.password().isEmpty()) {
            throw ApiError.invalid("Nhập tài khoản và mật khẩu.");
        }
        if (id.length() > 254 || request.password().getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
            throw ApiError.invalid("Thông tin đăng nhập vượt quá độ dài cho phép.");
        }
        rateLimiter.check("login", httpRequest.getRemoteAddr(), id);
        var credential = accounts.findCredential(id.strip());
        String hash = credential.map(Accounts.Credential::passwordHash).orElse(unusedPasswordHash);
        boolean matches = passwords.matches(request.password(), hash);
        if (!matches || credential.isEmpty()) {
            throw new ApiError(401, "INVALID_CREDENTIALS", "Tài khoản hoặc mật khẩu không chính xác.");
        }
        return sessions.start(credential.orElseThrow());
    }

    @PostMapping("/refresh")
    Sessions.RefreshedToken refresh(@RequestBody(required = false) RefreshRequest request,
                                    @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        String fromHeader = authorization != null && authorization.regionMatches(true, 0, "Bearer ", 0, 7)
                ? authorization.substring(7) : null;
        return sessions.refresh(firstPresent(request == null ? null : request.refreshToken(), fromHeader));
    }

    @GetMapping("/me")
    Map<String, Account> me(@AuthenticationPrincipal Jwt access) {
        return Map.of("admin", sessions.requireAccount(access));
    }

    @PostMapping("/logout")
    Map<String, String> logout(@AuthenticationPrincipal Jwt access, @RequestBody(required = false) RefreshRequest request) {
        sessions.revoke(access, request == null ? null : request.refreshToken());
        return Map.of("message", "Đã đăng xuất.");
    }

    record PasswordRequest(String currentPassword, String newPassword) {
        @Override public String toString() { return "PasswordRequest[redacted]"; }
    }

    @PostMapping("/change-password")
    Map<String, String> changePassword(@AuthenticationPrincipal Jwt access, @RequestBody PasswordRequest request) {
        passwordChange.change(access, request.currentPassword(), request.newPassword());
        return Map.of("message", "Đã đổi mật khẩu.");
    }

    @ExceptionHandler(JwtException.class)
    ResponseEntity<Map<String, Object>> invalidToken() {
        return ResponseEntity.status(401)
                .body(Map.of("error", Map.of("code", "INVALID_TOKEN", "message", "Phiên đã hết hạn hoặc không hợp lệ.")));
    }

    private static String firstPresent(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) return value;
        }
        return null;
    }
}
