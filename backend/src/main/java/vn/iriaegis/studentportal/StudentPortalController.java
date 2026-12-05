package vn.iriaegis.studentportal;

import java.util.Map;
import java.util.UUID;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import vn.iriaegis.biometrics.BiometricVerification;
import vn.iriaegis.biometrics.LivenessChallengeService;
import vn.iriaegis.web.ApiError;

@RestController
@RequestMapping("/api/v1/student")
class StudentPortalController {
    private final StudentAuth auth;
    private final StudentPortalService portal;
    private final BiometricVerification biometrics;
    private final LivenessChallengeService challenges;

    StudentPortalController(StudentAuth auth, StudentPortalService portal,
                            BiometricVerification biometrics, LivenessChallengeService challenges) {
        this.auth = auth;
        this.portal = portal;
        this.biometrics = biometrics;
        this.challenges = challenges;
    }

    record LoginRequest(String studentId, String email, String id, String password) {
        @Override public String toString() { return "StudentLoginRequest[redacted]"; }
    }

    record PasswordChangeRequest(String currentPassword, String newPassword) {
        @Override public String toString() { return "StudentPasswordChangeRequest[redacted]"; }
    }

    @PostMapping("/auth/login")
    StudentAuth.StudentLoginResult login(@RequestBody LoginRequest req, HttpServletRequest httpRequest) {
        String identifier = firstPresent(req.studentId(), req.email(), req.id());
        return auth.login(identifier, req.password(), httpRequest.getRemoteAddr());
    }

    @PostMapping("/auth/logout")
    Map<String, String> logout(@AuthenticationPrincipal Jwt token) {
        auth.logout(token);
        return Map.of("message", "Đã đăng xuất.");
    }

    @GetMapping("/me")
    StudentPortalService.Dashboard me(@AuthenticationPrincipal Jwt token) {
        return portal.dashboard(auth.requireStudentId(token));
    }

    @GetMapping("/attendance")
    Map<String, Object> attendance(@AuthenticationPrincipal Jwt token) {
        var items = portal.history(auth.requireStudentId(token));
        return Map.of("items", items, "total", items.size());
    }

    @PostMapping(value = "/face", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    Map<String, Object> enrollFace(
            @AuthenticationPrincipal Jwt token,
            @RequestParam(name = "file", required = false) MultipartFile file,
            @RequestParam(name = "liveness_challenge_id", required = false) UUID challengeId,
            @RequestParam(name = "liveness_flash_order", required = false) String flashOrder,
            @RequestParam(name = "liveness_signature", required = false) String signature,
            @RequestParam(name = "liveness_observed_order", required = false) String observedOrder) {
        if (file == null) throw new ApiError(400, "MISSING_FILE", "Gửi kèm ảnh khuôn mặt chụp trực tiếp.");
        String studentId = auth.requireStudentId(token);
        challenges.verifyAndConsume(challengeId, flashOrder, signature, observedOrder);
        var result = biometrics.enrollSelfFace(studentId, file);
        return Map.of(
                "message", "Đã đăng ký và khóa dữ liệu khuôn mặt thành công.",
                "face_enrolled", result.faceEnrolled(),
                "face_locked", true,
                "model_version", result.modelVersion());
    }

    @PostMapping("/change-password")
    Map<String, String> changePassword(@AuthenticationPrincipal Jwt token,
                                       @RequestBody PasswordChangeRequest req) {
        portal.changePassword(auth.requireStudentId(token), req.currentPassword(), req.newPassword());
        return Map.of("message", "Đã đổi mật khẩu.");
    }

    private static String firstPresent(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) return v;
        }
        return null;
    }
}
