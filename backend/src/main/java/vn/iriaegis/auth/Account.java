package vn.iriaegis.auth;

import java.time.OffsetDateTime;
import java.util.UUID;

public record Account(String adminId, UUID uuid, String email, String fullName,
                      String adminCode, String role, int isFirstLogin, String phone,
                      OffsetDateTime updatedAt) {
    public boolean isSuperAdmin() {
        return "SUPER_ADMIN".equals(role);
    }
}
