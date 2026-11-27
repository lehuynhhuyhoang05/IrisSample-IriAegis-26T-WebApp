package vn.iriaegis.system;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.iriaegis.web.QueryParams;

@Component
class RootAdminBootstrap implements ApplicationRunner {
    private static final Logger LOG = LoggerFactory.getLogger(RootAdminBootstrap.class);

    private final JdbcClient db;
    private final BCryptPasswordEncoder passwords;
    private final String email;
    private final String password;
    private final String fullName;

    RootAdminBootstrap(JdbcClient db, BCryptPasswordEncoder passwords,
                       @Value("${IRIAEGIS_BOOTSTRAP_ADMIN_EMAIL:}") String email,
                       @Value("${IRIAEGIS_BOOTSTRAP_ADMIN_PASSWORD:}") String password,
                       @Value("${IRIAEGIS_BOOTSTRAP_ADMIN_NAME:Quản trị hệ thống}") String fullName) {
        this.db = db;
        this.passwords = passwords;
        this.email = email == null ? "" : email.strip();
        this.password = password == null ? "" : password;
        this.fullName = fullName == null || fullName.isBlank() ? "Quản trị hệ thống" : fullName.strip();
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (email.isEmpty() && password.isEmpty()) return;
        if (email.isEmpty() || password.isEmpty()) {
            throw new IllegalArgumentException("Set both IRIAEGIS_BOOTSTRAP_ADMIN_EMAIL and IRIAEGIS_BOOTSTRAP_ADMIN_PASSWORD");
        }
        String validEmail = QueryParams.requireEmail(email, "Invalid IRIAEGIS_BOOTSTRAP_ADMIN_EMAIL");
        int size = password.getBytes(StandardCharsets.UTF_8).length;
        if (size < 12 || size > 72) {
            throw new IllegalArgumentException("IRIAEGIS_BOOTSTRAP_ADMIN_PASSWORD must be 12–72 UTF-8 bytes");
        }
        boolean hasSuperAdmin = db.sql("SELECT EXISTS (SELECT 1 FROM admin_account WHERE role = 'SUPER_ADMIN')")
                .query(Boolean.class).single();
        if (hasSuperAdmin) return;
        int inserted = db.sql("""
                INSERT INTO admin_account (admin_id, uuid, email, full_name, password_hash, role, is_first_login)
                VALUES ('ROOT-ADMIN', :uuid, :email, :name, :hash, 'SUPER_ADMIN', 1)
                ON CONFLICT DO NOTHING
                """).param("uuid", UUID.randomUUID()).param("email", validEmail)
                .param("name", fullName).param("hash", passwords.encode(password)).update();
        if (inserted > 0) LOG.info("Bootstrapped initial SUPER_ADMIN account (ROOT-ADMIN)");
    }
}
