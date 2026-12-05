package vn.iriaegis.auth;

import java.nio.charset.StandardCharsets;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.iriaegis.web.ApiError;

@Service
class PasswordChange {
    private final Accounts accounts;
    private final Sessions sessions;
    private final BCryptPasswordEncoder passwords;

    PasswordChange(Accounts accounts, Sessions sessions, BCryptPasswordEncoder passwords) {
        this.accounts = accounts;
        this.sessions = sessions;
        this.passwords = passwords;
    }

    @Transactional
    void change(Jwt token, String current, String next) {
        if (current == null || current.isEmpty() || current.getBytes(StandardCharsets.UTF_8).length > 72
                || next == null || next.isBlank() || next.length() < 6 || next.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw ApiError.invalid("Nhập mật khẩu hiện tại và mật khẩu mới từ 6 ký tự, tối đa 72 byte UTF-8.");
        }
        var credential = accounts.lockCredential(token.getSubject())
                .orElseThrow(() -> new BadJwtException("Account is unavailable"));
        sessions.requireAccount(token);
        if (!passwords.matches(current, credential.passwordHash())) {
            throw new ApiError(400, "WRONG_CURRENT_PASSWORD", "Mật khẩu hiện tại không chính xác.");
        }
        accounts.replacePassword(credential.account().adminId(), passwords.encode(next));
    }
}
