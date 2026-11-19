package vn.iriaegis.auth;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class Accounts {
    private final JdbcClient db;

    Accounts(JdbcClient db) {
        this.db = db;
    }

    record Credential(Account account, String passwordHash) {}

    Optional<Credential> findCredential(String identifier) {
        List<Credential> matches = db.sql("""
                SELECT * FROM admin_account
                WHERE lower(email) = lower(:id) OR lower(admin_id) = lower(:id) OR lower(admin_code) = lower(:id)
                LIMIT 2
                """).param("id", identifier)
                .query((row, index) -> new Credential(read(row), row.getString("password_hash"))).list();
        return matches.size() == 1 ? Optional.of(matches.getFirst()) : Optional.empty();
    }

    Optional<Account> findActiveSession(UUID sessionId, String adminId) {
        return db.sql("""
                SELECT a.* FROM admin_account a JOIN auth_session s USING (admin_id)
                WHERE s.id = :session AND s.admin_id = :admin AND s.expires_at > now()
                """).param("session", sessionId).param("admin", adminId)
                .query((row, index) -> read(row)).optional();
    }

    private static Account read(ResultSet row) throws SQLException {
        return new Account(row.getString("admin_id"), row.getObject("uuid", UUID.class),
                row.getString("email"), row.getString("full_name"), row.getString("admin_code"),
                row.getString("role"), row.getInt("is_first_login"));
    }
}
