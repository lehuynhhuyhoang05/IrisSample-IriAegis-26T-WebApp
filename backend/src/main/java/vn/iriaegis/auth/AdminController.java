package vn.iriaegis.auth;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.iriaegis.web.ApiError;

@RestController
class AdminController {
    private final Accounts accounts;
    private final Sessions sessions;
    private final BCryptPasswordEncoder passwords;

    AdminController(Accounts accounts, Sessions sessions, BCryptPasswordEncoder passwords) {
        this.accounts = accounts;
        this.sessions = sessions;
        this.passwords = passwords;
    }

    record Registration(String adminId, String adminCode, String email, String fullName, String phone,
                        String role, String password) {
        @Override public String toString() { return "Registration[redacted]"; }
    }

    @PostMapping("/api/v1/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    Account register(@AuthenticationPrincipal Jwt token, @RequestBody Registration input) {
        Account actor = sessions.requireReadyAccount(token);
        if (!actor.isSuperAdmin()) throw new ApiError(403, "FORBIDDEN", "Chỉ Super Admin được tạo tài khoản.");
        String email = trimmed(input.email(), 254);
        String name = trimmed(input.fullName(), 200);
        String id = trimmed(input.adminId(), 80);
        String code = trimmed(input.adminCode(), 80);
        String phone = trimmed(input.phone(), 40);
        String role = input.role() == null ? "ADMIN" : input.role();
        String password = input.password();
        if (email == null || !email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+") || name == null
                || password == null || password.isBlank() || password.length() < 6
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw ApiError.invalid("Nhập họ tên, email hợp lệ và mật khẩu từ 6 ký tự, tối đa 72 byte UTF-8.");
        }
        if (!role.equals("ADMIN") && !role.equals("SUPER_ADMIN")) throw ApiError.invalid("Vai trò không hợp lệ.");
        UUID uuid = UUID.randomUUID();
        if (id == null) id = "ADM-" + uuid;
        if (!id.matches("[A-Za-z0-9][A-Za-z0-9._-]*") || (code != null && !code.matches("[A-Za-z0-9][A-Za-z0-9._-]*"))) {
            throw ApiError.invalid("Mã tài khoản và mã giảng viên chỉ dùng chữ, số, dấu chấm, gạch ngang hoặc gạch dưới.");
        }
        return accounts.create(new Account(id, uuid, email, name, code, role, 1, phone, null), passwords.encode(password));
    }

    @GetMapping("/api/v1/admins")
    Accounts.Page list(@AuthenticationPrincipal Jwt token,
                       @RequestParam(defaultValue = "50") int limit,
                       @RequestParam(defaultValue = "0") int offset,
                       @RequestParam(required = false) String q,
                       @RequestParam(required = false) String role,
                       @RequestParam(defaultValue = "admin_id") String sort) {
        return accounts.list(sessions.requireReadyAccount(token), limit, offset, q, role, sort);
    }

    @GetMapping("/api/v1/admins/{id}")
    Account detail(@AuthenticationPrincipal Jwt token, @PathVariable String id) {
        Account actor = sessions.requireReadyAccount(token);
        if (!actor.isSuperAdmin() && !actor.adminId().equals(id)) {
            throw new ApiError(403, "FORBIDDEN", "Bạn chỉ được xem tài khoản của mình.");
        }
        return accounts.get(id);
    }

    private static String trimmed(String value, int maximum) {
        if (value == null || value.isBlank()) return null;
        String trimmed = value.strip();
        if (trimmed.length() > maximum) throw ApiError.invalid("Thông tin tài khoản vượt quá độ dài cho phép.");
        return trimmed;
    }
}
