package vn.iriaegis.auth;

import java.nio.charset.StandardCharsets;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import vn.iriaegis.web.ApiError;
import vn.iriaegis.web.PageResult;
import vn.iriaegis.web.QueryParams;

@Service
public class Accounts {
    private static final Map<String, String> SORT_COLUMNS = Map.of(
            "admin_id", "admin_id",
            "email", "email",
            "full_name", "full_name",
            "role", "role",
            "updated_at", "updated_at");

    private final JdbcClient db;
    private final BCryptPasswordEncoder passwords;

    Accounts(JdbcClient db, BCryptPasswordEncoder passwords) {
        this.db = db;
        this.passwords = passwords;
    }

    record Credential(Account account, String passwordHash) {}
    record Registration(String adminId, String adminCode, String email, String fullName, String phone,
                        String role, String password) {
        @Override public String toString() { return "Registration[redacted]"; }
    }

    Optional<Credential> findCredential(String identifier) {
        return db.sql("""
                SELECT * FROM admin_account
                WHERE lower(email) = lower(:id) OR lower(admin_id) = lower(:id) OR lower(admin_code) = lower(:id)
                ORDER BY CASE WHEN lower(email) = lower(:id) THEN 0
                              WHEN lower(admin_id) = lower(:id) THEN 1 ELSE 2 END
                LIMIT 1
                """).param("id", identifier)
                .query((row, index) -> new Credential(read(row), row.getString("password_hash"))).optional();
    }

    Optional<Account> findActiveSession(UUID sessionId, String adminId) {
        return db.sql("""
                SELECT a.* FROM admin_account a JOIN auth_session s USING (admin_id)
                WHERE s.id = :session AND s.admin_id = :admin AND s.expires_at > now()
                """).param("session", sessionId).param("admin", adminId)
                .query((row, index) -> read(row)).optional();
    }

    Optional<Credential> lockCredential(String adminId) {
        return db.sql("SELECT * FROM admin_account WHERE admin_id = :id FOR UPDATE")
                .param("id", adminId)
                .query((row, index) -> new Credential(read(row), row.getString("password_hash"))).optional();
    }

    void replacePassword(String adminId, String hash) {
        db.sql("UPDATE admin_account SET password_hash = :hash, is_first_login = 0, updated_at = now() WHERE admin_id = :id")
                .param("id", adminId).param("hash", hash).update();
        db.sql("DELETE FROM auth_session WHERE admin_id = :id").param("id", adminId).update();
        db.sql("DELETE FROM password_reset_token WHERE admin_id = :id").param("id", adminId).update();
    }

    Optional<Account> findByEmail(String email) {
        return db.sql("SELECT * FROM admin_account WHERE lower(email) = lower(:email)")
                .param("email", email).query((row, index) -> read(row)).optional();
    }

    @Transactional
    Account register(Account actor, Registration input) {
        if (!actor.isSuperAdmin()) throw new ApiError(403, "FORBIDDEN", "Chỉ Super Admin được tạo tài khoản.");
        String tooLong = "Thông tin tài khoản vượt quá độ dài cho phép.";
        String email = QueryParams.optionalEmail(input.email(), "Nhập họ tên, email hợp lệ và mật khẩu từ 6 ký tự, tối đa 72 byte UTF-8.");
        String name = QueryParams.optionalText(input.fullName(), 200, tooLong);
        String id = QueryParams.optionalText(input.adminId(), 80, tooLong);
        String code = QueryParams.optionalText(input.adminCode(), 80, tooLong);
        String phone = QueryParams.optionalText(input.phone(), 40, tooLong);
        String role = input.role() == null ? "ADMIN" : input.role();
        String password = input.password();
        if (email == null || name == null || password == null || password.isBlank()
                || password.length() < 6 || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw ApiError.invalid("Nhập họ tên, email hợp lệ và mật khẩu từ 6 ký tự, tối đa 72 byte UTF-8.");
        }
        if (!role.equals("ADMIN") && !role.equals("SUPER_ADMIN")) throw ApiError.invalid("Vai trò không hợp lệ.");
        UUID uuid = UUID.randomUUID();
        if (id == null) id = "ADM-" + uuid;
        if (!QueryParams.isValidCode(id) || (code != null && !QueryParams.isValidCode(code))) {
            throw ApiError.invalid("Mã tài khoản và mã giảng viên chỉ dùng chữ, số, dấu chấm, gạch ngang hoặc gạch dưới.");
        }
        return create(new Account(id, uuid, email, name, code, role, 1, phone, null), passwords.encode(password));
    }

    Account create(Account account, String hash) {
        return db.sql("""
                INSERT INTO admin_account (admin_id, uuid, email, full_name, admin_code, password_hash, role, is_first_login, phone)
                VALUES (:id, :uuid, :email, :name, :code, :hash, :role, :first, :phone)
                ON CONFLICT DO NOTHING RETURNING *
                """).param("id", account.adminId()).param("uuid", account.uuid())
                .param("email", account.email()).param("name", account.fullName())
                .param("code", account.adminCode(), Types.VARCHAR).param("hash", hash).param("role", account.role())
                .param("first", account.isFirstLogin()).param("phone", account.phone(), Types.VARCHAR)
                .query((row, index) -> read(row)).optional()
                .orElseThrow(() -> new ApiError(409, "CONFLICT", "Email hoặc mã tài khoản đã được sử dụng."));
    }

    public Account get(String id) {
        return db.sql("SELECT * FROM admin_account WHERE admin_id = :id").param("id", id)
                .query((row, index) -> read(row)).optional()
                .orElseThrow(() -> new ApiError(404, "NOT_FOUND", "Không tìm thấy tài khoản."));
    }

    Account detail(Account actor, String id) {
        if (!actor.isSuperAdmin() && !actor.adminId().equals(id)) {
            throw new ApiError(403, "FORBIDDEN", "Bạn chỉ được xem tài khoản của mình.");
        }
        return get(id);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    PageResult<Account> list(Account actor, int limit, int offset, String q, String role, String sort) {
        QueryParams.requirePage(limit, offset);
        var filters = new ArrayList<String>();
        var params = new HashMap<String, Object>();
        if (!actor.isSuperAdmin()) {
            filters.add("admin_id = :self");
            params.put("self", actor.adminId());
        }
        if (q != null && !q.isBlank()) {
            filters.add("strpos(lower(admin_id || ' ' || email || ' ' || full_name), lower(:q)) > 0");
            params.put("q", q.strip());
        }
        if (role != null && !role.isBlank()) {
            if (!role.equals("ADMIN") && !role.equals("SUPER_ADMIN")) throw ApiError.invalid("Vai trò không hợp lệ.");
            filters.add("role = :role");
            params.put("role", role);
        }
        String where = filters.isEmpty() ? "" : " WHERE " + String.join(" AND ", filters);
        String order = QueryParams.orderBy(sort, SORT_COLUMNS, "admin_id", "Trường sắp xếp tài khoản không hợp lệ.");
        long total = db.sql("SELECT count(*) FROM admin_account" + where).params(params).query(Long.class).single();
        List<Account> rows = db.sql("SELECT * FROM admin_account" + where + order + " LIMIT :limit OFFSET :offset")
                .params(params).param("limit", limit).param("offset", offset).query((row, index) -> read(row)).list();
        return new PageResult<>(rows, total, limit, offset);
    }

    private static Account read(ResultSet row) throws SQLException {
        return new Account(row.getString("admin_id"), row.getObject("uuid", UUID.class),
                row.getString("email"), row.getString("full_name"), row.getString("admin_code"),
                row.getString("role"), row.getInt("is_first_login"), row.getString("phone"),
                row.getObject("updated_at", OffsetDateTime.class));
    }
}
