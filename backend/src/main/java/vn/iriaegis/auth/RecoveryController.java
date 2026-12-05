package vn.iriaegis.auth;

import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.iriaegis.web.QueryParams;

@RestController
@RequestMapping("/api/v1/auth")
class RecoveryController {
    private final PasswordRecovery recovery;
    private final AuthRateLimiter rateLimiter;

    RecoveryController(PasswordRecovery recovery, AuthRateLimiter rateLimiter) {
        this.recovery = recovery;
        this.rateLimiter = rateLimiter;
    }

    record ForgotRequest(String email) {}
    record ResetRequest(String email, String resetToken, String newPassword) {
        @Override public String toString() { return "ResetRequest[redacted]"; }
    }

    @PostMapping("/forgot-password")
    Map<String, Object> forgot(@RequestBody ForgotRequest request, HttpServletRequest httpRequest) {
        String email = QueryParams.requireEmail(request.email(), "Nhập địa chỉ email hợp lệ.");
        rateLimiter.check("forgot", httpRequest.getRemoteAddr(), email);
        recovery.sendCode(email);
        return Map.of("message", "Nếu email tồn tại, mã đặt lại mật khẩu sẽ được gửi.",
                "expires_in", PasswordRecovery.EXPIRES_SECONDS);
    }

    @PostMapping("/reset-password")
    Map<String, String> reset(@RequestBody ResetRequest request, HttpServletRequest httpRequest) {
        String email = QueryParams.requireEmail(request.email(), "Nhập địa chỉ email hợp lệ.");
        rateLimiter.check("reset", httpRequest.getRemoteAddr(), email);
        recovery.reset(email, request.resetToken(), request.newPassword());
        return Map.of("message", "Đã đặt lại mật khẩu.");
    }
}
