package vn.iriaegis.studentportal;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.iriaegis.auth.AuthRateLimiter;
import vn.iriaegis.web.ApiError;

/**
 * Isolated authentication service for Student Portal accounts backed by the existing student table.
 * Tokens carry token_use="student_access" and are rejected by admin/teacher security filters.
 */
@Service
public class StudentAuth {
    private static final String ISSUER = "iriaegis";
    private static final String TOKEN_USE = "student_access";
    private static final Duration SESSION_LIFETIME = Duration.ofHours(8);

    private final JdbcClient db;
    private final BCryptPasswordEncoder passwords;
    private final JwtEncoder encoder;
    private final JwtDecoder decoder;
    private final AuthRateLimiter rateLimiter;
    private final String unusedHash;

    StudentAuth(JdbcClient db, BCryptPasswordEncoder passwords, JwtEncoder encoder,
                JwtDecoder decoder, AuthRateLimiter rateLimiter) {
        this.db = db;
        this.passwords = passwords;
        this.encoder = encoder;
        this.decoder = decoder;
        this.rateLimiter = rateLimiter;
        this.unusedHash = passwords.encode(UUID.randomUUID().toString());
    }

    public record StudentProfile(String studentId, String fullName, String email, String phone,
                                 boolean hasFaceTemplate, boolean faceLocked) {}

    public record StudentLoginResult(String accessToken, String tokenType, long expiresIn, StudentProfile student) {
        @Override public String toString() { return "StudentLoginResult[redacted]"; }
    }

    private record CredentialRow(StudentProfile profile, String passwordHash) {}

    @Transactional
    public StudentLoginResult login(String identifier, String password, String clientIp) {
        if (identifier == null || identifier.isBlank() || password == null || password.isEmpty()) {
            throw ApiError.invalid("Nhập mã sinh viên (hoặc email) và mật khẩu.");
        }
        String id = identifier.strip();
        if (id.length() > 254 || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw ApiError.invalid("Thông tin đăng nhập vượt độ dài cho phép.");
        }
        rateLimiter.check("student-login", clientIp, id);

        var matchesFound = db.sql("""
                SELECT st.student_id, st.full_name, st.email, st.phone, st.checkin_password_hash,
                       EXISTS (SELECT 1 FROM student_face_embedding fe WHERE fe.student_id = st.student_id) AS has_face_template,
                       coalesce((SELECT fe.face_locked FROM student_face_embedding fe WHERE fe.student_id = st.student_id), false) AS face_locked
                FROM student st
                WHERE st.deleted_at IS NULL
                  AND (st.student_id = :id OR lower(st.email) = lower(:id))
                ORDER BY CASE WHEN st.student_id = :id THEN 0 ELSE 1 END, st.student_id
                LIMIT 2
                """).param("id", id).query((row, idx) -> new CredentialRow(
                new StudentProfile(row.getString("student_id"), row.getString("full_name"),
                        row.getString("email"), row.getString("phone"),
                        row.getBoolean("has_face_template"), row.getBoolean("face_locked")),
                row.getString("checkin_password_hash"))).list();

        if (matchesFound.size() > 1 && !id.equals(matchesFound.getFirst().profile().studentId())) {
            throw new ApiError(409, "AMBIGUOUS_EMAIL",
                    "Email này trùng với nhiều hồ sơ sinh viên. Vui lòng đăng nhập bằng Mã sinh viên (MSSV).");
        }
        Optional<CredentialRow> found = matchesFound.stream().findFirst();

        String hash = found.map(CredentialRow::passwordHash).filter(h -> h != null && !h.isBlank()).orElse(unusedHash);
        boolean matches = passwords.matches(password, hash);
        if (!matches || found.isEmpty() || found.orElseThrow().passwordHash() == null) {
            throw new ApiError(401, "INVALID_CREDENTIALS",
                    "Mã sinh viên/email hoặc mật khẩu không chính xác (hoặc tài khoản chưa đặt mật khẩu).");
        }

        StudentProfile profile = found.orElseThrow().profile();
        Instant now = Instant.now();
        Instant expires = now.plus(SESSION_LIFETIME);
        UUID sid = UUID.randomUUID();
        db.sql("DELETE FROM student_auth_session WHERE student_id = :student AND expires_at <= now()")
                .param("student", profile.studentId()).update();
        db.sql("INSERT INTO student_auth_session (id, student_id, expires_at) VALUES (:id, :student, :exp)")
                .param("id", sid).param("student", profile.studentId())
                .param("exp", OffsetDateTime.ofInstant(expires, ZoneOffset.UTC)).update();

        var claims = JwtClaimsSet.builder()
                .issuer(ISSUER)
                .subject(profile.studentId())
                .issuedAt(now)
                .expiresAt(expires)
                .id(UUID.randomUUID().toString())
                .claim("sid", sid.toString())
                .claim("token_use", TOKEN_USE)
                .claim("role", "STUDENT")
                .build();
        String token = encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
        return new StudentLoginResult(token, "Bearer", SESSION_LIFETIME.toSeconds(), profile);
    }

    public Jwt decodeAccess(String token) {
        if (token == null || token.isBlank()) throw new BadJwtException("Missing student token");
        Jwt jwt = decoder.decode(token);
        if (!TOKEN_USE.equals(jwt.getClaimAsString("token_use")) || jwt.getExpiresAt() == null) {
            throw new BadJwtException("Not a student access token");
        }
        requireStudentId(jwt);
        return jwt;
    }

    public Optional<String> tryDecodeStudentId(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return Optional.empty();
        }
        try {
            Jwt jwt = decodeAccess(authorizationHeader.substring(7).strip());
            return Optional.of(jwt.getSubject());
        } catch (Exception ignored) {
            return Optional.empty();
        }
    }

    public String requireStudentId(Jwt jwt) {
        UUID sid = UUID.fromString(jwt.getClaimAsString("sid"));
        String studentId = jwt.getSubject();
        boolean active = db.sql("""
                SELECT EXISTS (
                    SELECT 1 FROM student_auth_session s
                    JOIN student st USING (student_id)
                    WHERE s.id = :sid AND s.student_id = :student AND s.expires_at > now() AND st.deleted_at IS NULL
                )
                """).param("sid", sid).param("student", studentId).query(Boolean.class).single();
        if (!active) throw new BadJwtException("Student session expired or revoked");
        return studentId;
    }

    @Transactional
    public void logout(Jwt jwt) {
        UUID sid = UUID.fromString(jwt.getClaimAsString("sid"));
        db.sql("DELETE FROM student_auth_session WHERE id = :sid AND student_id = :student")
                .param("sid", sid).param("student", jwt.getSubject()).update();
    }
}
