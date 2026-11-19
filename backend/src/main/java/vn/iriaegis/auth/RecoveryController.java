package vn.iriaegis.auth;

import java.util.Map;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.iriaegis.web.ApiError;

@RestController
@RequestMapping("/api/v1/auth")
class RecoveryController {
    private final PasswordRecovery recovery;

    RecoveryController(PasswordRecovery recovery) {
        this.recovery = recovery;
    }

    record ForgotRequest(String email) {}
    record ResetRequest(String email, String resetToken, String newPassword) {
        @Override public String toString() { return "ResetRequest[redacted]"; }
    }

    @PostMapping("/forgot-password")
    Map<String, Object> forgot(@RequestBody ForgotRequest request) {
        recovery.sendCode(email(request.email()));
        return Map.of("message", "Nếu email tồn tại, mã đặt lại mật khẩu sẽ được gửi.",
                "expires_in", PasswordRecovery.EXPIRES_SECONDS);
    }

    @PostMapping("/reset-password")
    Map<String, String> reset(@RequestBody ResetRequest request) {
        recovery.reset(email(request.email()), request.resetToken(), request.newPassword());
        return Map.of("message", "Đã đặt lại mật khẩu.");
    }

    private static String email(String value) {
        if (value == null || value.length() > 254 || !value.strip().matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) {
            throw ApiError.invalid("Nhập địa chỉ email hợp lệ.");
        }
        return value.strip();
    }
}
