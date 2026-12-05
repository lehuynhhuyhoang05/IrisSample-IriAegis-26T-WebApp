package vn.iriaegis.system;

import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("demo")
class DemoSeed implements ApplicationRunner {
    private final JdbcClient db;
    private final BCryptPasswordEncoder passwords;
    private final String password;
    private final String adminPassword;

    DemoSeed(JdbcClient db, BCryptPasswordEncoder passwords,
             @Value("${IRIAEGIS_DEMO_PASSWORD}") String password,
             @Value("${IRIAEGIS_DEMO_ADMIN_PASSWORD:}") String adminPassword) {
        this.db = db;
        this.passwords = passwords;
        this.password = password;
        this.adminPassword = adminPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        int size = password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length;
        if (size < 12 || size > 72) throw new IllegalArgumentException("IRIAEGIS_DEMO_PASSWORD must be 12–72 UTF-8 bytes");
        seedTeacher("DEMO-01", "teacher.one@example.test", "Giảng viên Một", "WEB301", "Phát triển ứng dụng Web");
        seedTeacher("DEMO-02", "teacher.two@example.test", "Giảng viên Hai", "DB201", "Cơ sở dữ liệu");
        if (!adminPassword.isBlank()) {
            int adminSize = adminPassword.getBytes(java.nio.charset.StandardCharsets.UTF_8).length;
            if (adminPassword.equals(password) || adminSize < 12 || adminSize > 72) {
                throw new IllegalArgumentException("Set a distinct demo admin password of 12–72 UTF-8 bytes");
            }
            db.sql("""
                    INSERT INTO admin_account (admin_id, uuid, email, full_name, password_hash, role, is_first_login)
                    VALUES ('DEMO-ROOT', :uuid, 'admin@example.test', 'Quản trị demo', :hash, 'SUPER_ADMIN', 1)
                    ON CONFLICT (admin_id) DO NOTHING
                    """).param("uuid", UUID.randomUUID()).param("hash", passwords.encode(adminPassword)).update();
        }
    }

    private void seedTeacher(String id, String email, String name, String subject, String subjectName) {
        db.sql("""
                INSERT INTO admin_account (admin_id, uuid, email, full_name, admin_code, password_hash, role)
                VALUES (:id, :uuid, :email, :name, :id, :hash, 'ADMIN') ON CONFLICT (admin_id) DO NOTHING
                """).param("id", id).param("uuid", UUID.randomUUID()).param("email", email)
                .param("name", name).param("hash", passwords.encode(password)).update();
        db.sql("""
                INSERT INTO subject (subject_id, subject_name, time_slot, created_by, instructor_id)
                VALUES (:subject, :name, 'Thứ 2 (07:30 - 09:30)', :admin, :admin) ON CONFLICT (subject_id) DO NOTHING
                """).param("subject", subject).param("name", subjectName).param("admin", id).update();
    }
}
