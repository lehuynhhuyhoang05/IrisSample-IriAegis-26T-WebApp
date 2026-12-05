package vn.iriaegis.auth;

import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.iriaegis.web.ApiError;

@Service
public class Sessions {
    static final String ISSUER = "iriaegis";
    static final Duration ACCESS_LIFETIME = Duration.ofHours(1);
    private static final Duration REFRESH_LIFETIME = Duration.ofDays(7);

    private final JdbcClient db;
    private final Accounts accounts;
    private final JwtEncoder encoder;
    private final JwtDecoder decoder;

    Sessions(JdbcClient db, Accounts accounts, JwtEncoder encoder, JwtDecoder decoder) {
        this.db = db;
        this.accounts = accounts;
        this.encoder = encoder;
        this.decoder = decoder;
    }

    record LoginTokens(String accessToken, String refreshToken, String tokenType, long expiresIn, Account admin) {
        @Override public String toString() { return "LoginTokens[redacted]"; }
    }

    record RefreshedToken(String accessToken, String tokenType, long expiresIn) {
        @Override public String toString() { return "RefreshedToken[redacted]"; }
    }

    @Transactional
    LoginTokens start(Accounts.Credential credential) {
        Account account = accounts.lockCredential(credential.account().adminId())
                .filter(current -> current.passwordHash().equals(credential.passwordHash()))
                .map(Accounts.Credential::account)
                .orElseThrow(() -> new ApiError(401, "INVALID_CREDENTIALS", "Tài khoản hoặc mật khẩu không chính xác."));
        Instant now = Instant.now();
        Instant expires = now.plus(REFRESH_LIFETIME);
        UUID sessionId = UUID.randomUUID();
        db.sql("DELETE FROM auth_session WHERE admin_id = :admin AND expires_at <= now()")
                .param("admin", account.adminId()).update();
        db.sql("INSERT INTO auth_session (id, admin_id, expires_at) VALUES (:id, :admin, :expiry)")
                .param("id", sessionId).param("admin", account.adminId())
                .param("expiry", OffsetDateTime.ofInstant(expires, ZoneOffset.UTC)).update();
        return new LoginTokens(sign(account.adminId(), sessionId, "access", now, now.plus(ACCESS_LIFETIME)),
                sign(account.adminId(), sessionId, "refresh", now, expires), "Bearer",
                ACCESS_LIFETIME.toSeconds(), account);
    }

    RefreshedToken refresh(String token) {
        Jwt verified = verify(token, "refresh");
        requireAccount(verified);
        Instant now = Instant.now();
        Instant limit = now.plus(ACCESS_LIFETIME);
        Instant expiry = limit.isBefore(verified.getExpiresAt()) ? limit : verified.getExpiresAt();
        return new RefreshedToken(sign(verified.getSubject(), id(verified), "access", now, expiry),
                "Bearer", Math.max(0, Duration.between(now, expiry).toSeconds()));
    }

    public Account requireAccount(Jwt token) {
        return accounts.findActiveSession(id(token), token.getSubject())
                .orElseThrow(() -> new BadJwtException("Session is expired or revoked"));
    }

    public Account requireReadyAccount(Jwt token) {
        Account account = requireAccount(token);
        if (account.isFirstLogin() == 1) {
            throw new ApiError(403, "PASSWORD_CHANGE_REQUIRED", "Hãy đổi mật khẩu lần đầu để tiếp tục.");
        }
        return account;
    }

    Jwt decodeAccess(String token) {
        Jwt access = verify(token, "access");
        requireAccount(access);
        return access;
    }

    void revoke(Jwt access, String refreshToken) {
        if (refreshToken != null && !refreshToken.isBlank()) {
            Jwt refresh = verify(refreshToken, "refresh");
            if (!id(access).equals(id(refresh)) || !access.getSubject().equals(refresh.getSubject())) {
                throw new BadJwtException("Session mismatch");
            }
        }
        db.sql("DELETE FROM auth_session WHERE id = :id AND admin_id = :admin")
                .param("id", id(access)).param("admin", access.getSubject()).update();
    }

    private Jwt verify(String token, String use) {
        if (token == null || token.isBlank()) throw new BadJwtException("Missing token");
        Jwt jwt = decoder.decode(token);
        if (!use.equals(jwt.getClaimAsString("token_use")) || jwt.getExpiresAt() == null) {
            throw new BadJwtException("Wrong token type");
        }
        return jwt;
    }

    private static UUID id(Jwt token) {
        return UUID.fromString(token.getClaimAsString("sid"));
    }

    private String sign(String admin, UUID sessionId, String use, Instant now, Instant expires) {
        var claims = JwtClaimsSet.builder().issuer(ISSUER).subject(admin)
                .issuedAt(now).expiresAt(expires).id(UUID.randomUUID().toString())
                .claim("sid", sessionId.toString()).claim("token_use", use).build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }
}
