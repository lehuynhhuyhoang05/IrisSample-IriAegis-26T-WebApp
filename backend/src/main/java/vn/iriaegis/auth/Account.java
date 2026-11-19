package vn.iriaegis.auth;

import java.util.UUID;

public record Account(String adminId, UUID uuid, String email, String fullName,
                      String adminCode, String role, int isFirstLogin) {
    public boolean isSuperAdmin() {
        return "SUPER_ADMIN".equals(role);
    }
}
