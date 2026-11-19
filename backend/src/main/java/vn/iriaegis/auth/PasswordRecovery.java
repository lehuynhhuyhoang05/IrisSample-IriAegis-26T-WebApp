package vn.iriaegis.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.task.TaskExecutor;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.iriaegis.web.ApiError;

@Service
class PasswordRecovery {
    static final int EXPIRES_SECONDS = 120;
    private static final Logger LOG = LoggerFactory.getLogger(PasswordRecovery.class);

    private final JdbcClient db;
    private final Accounts accounts;
    private final BCryptPasswordEncoder passwords;
    private final ObjectProvider<JavaMailSender> mail;
    private final TaskExecutor executor;
    private final String from;
    private final SecureRandom random = new SecureRandom();

    PasswordRecovery(JdbcClient db, Accounts accounts, BCryptPasswordEncoder passwords,
                     ObjectProvider<JavaMailSender> mail, @Qualifier("applicationTaskExecutor") TaskExecutor executor,
                     @Value("${iriaegis.auth.reset-from}") String from) {
        this.db = db;
        this.accounts = accounts;
        this.passwords = passwords;
        this.mail = mail;
        this.executor = executor;
        this.from = from;
    }

    void sendCode(String email) {
        JavaMailSender sender = mail.getIfAvailable();
        if (sender == null || from.isBlank()) {
            throw new ApiError(503, "MAIL_UNAVAILABLE", "Gửi email đặt lại mật khẩu chưa được cấu hình.");
        }
        try {
            executor.execute(() -> accounts.findByEmail(email).ifPresent(account -> deliver(sender, account)));
        } catch (TaskRejectedException busy) {
            throw new ApiError(503, "MAIL_UNAVAILABLE", "Dịch vụ gửi email đang bận. Hãy thử lại.");
        }
    }

    private void deliver(JavaMailSender sender, Account account) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String code = HexFormat.of().formatHex(bytes);
        String hash = digest(code);
        int issued = db.sql("""
                INSERT INTO password_reset_token (admin_id, token_hash, issued_at, expires_at)
                VALUES (:id, :hash, now(), now() + make_interval(secs => :expiry))
                ON CONFLICT (admin_id) DO UPDATE
                    SET token_hash = excluded.token_hash, issued_at = excluded.issued_at, expires_at = excluded.expires_at
                WHERE password_reset_token.issued_at < now() - interval '30 seconds'
                """).param("id", account.adminId()).param("hash", hash).param("expiry", EXPIRES_SECONDS).update();
        if (issued == 0) return;
        var message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(account.email());
        message.setSubject("Đặt lại mật khẩu IriAegis");
        message.setText("Mã đặt lại mật khẩu (hết hạn sau 120 giây):\n" + code);
        try {
            sender.send(message);
        } catch (MailException error) {
            db.sql("DELETE FROM password_reset_token WHERE admin_id = :id AND token_hash = :hash")
                    .param("id", account.adminId()).param("hash", hash).update();
            LOG.warn("Password recovery delivery failed ({})", error.getClass().getSimpleName());
        }
    }

    @Transactional
    void reset(String email, String code, String next) {
        if (code == null || code.isBlank() || next == null || next.isBlank() || next.length() < 6
                || next.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw ApiError.invalid("Nhập mã đặt lại và mật khẩu mới từ 6 ký tự, tối đa 72 byte UTF-8.");
        }
        if (!code.matches("[0-9a-f]{64}")) throw invalidToken();
        Account account = accounts.findByEmail(email).orElseThrow(this::invalidToken);
        accounts.lockCredential(account.adminId()).orElseThrow(this::invalidToken);
        int consumed = db.sql("""
                DELETE FROM password_reset_token WHERE admin_id = :id AND token_hash = :hash AND expires_at > now()
                """).param("id", account.adminId()).param("hash", digest(code)).update();
        if (consumed == 0) throw invalidToken();
        accounts.replacePassword(account.adminId(), passwords.encode(next));
    }

    private ApiError invalidToken() {
        return new ApiError(400, "INVALID_RESET_TOKEN", "Mã đặt lại mật khẩu không đúng hoặc đã hết hạn.");
    }

    private static String digest(String code) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(code.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException unavailable) {
            throw new IllegalStateException(unavailable);
        }
    }
}
