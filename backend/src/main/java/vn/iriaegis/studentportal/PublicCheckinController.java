package vn.iriaegis.studentportal;

import java.util.UUID;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import vn.iriaegis.attendance.ClassSessions;
import vn.iriaegis.auth.AuthRateLimiter;
import vn.iriaegis.biometrics.BiometricVerification;
import vn.iriaegis.biometrics.LivenessChallengeService;
import vn.iriaegis.web.ApiError;

/**
 * Public mobile check-in endpoints for students scanning a live rotating QR code.
 * Supports both logged-in Student Portal sessions (auto-filled studentId) and quick MSSV check-in.
 */
@RestController
@RequestMapping("/api/v1/checkin")
class PublicCheckinController {
    private final ClassSessions classSessions;
    private final BiometricVerification biometrics;
    private final LivenessChallengeService challenges;
    private final StudentAuth studentAuth;
    private final AuthRateLimiter rateLimiter;

    PublicCheckinController(ClassSessions classSessions, BiometricVerification biometrics,
                            LivenessChallengeService challenges,
                            StudentAuth studentAuth, AuthRateLimiter rateLimiter) {
        this.classSessions = classSessions;
        this.biometrics = biometrics;
        this.challenges = challenges;
        this.studentAuth = studentAuth;
        this.rateLimiter = rateLimiter;
    }

    @GetMapping("/session/{sessionId}")
    ClassSessions.PublicSession sessionInfo(@PathVariable UUID sessionId, HttpServletRequest httpRequest) {
        rateLimiter.check("qr-session", httpRequest.getRemoteAddr(), sessionId.toString());
        return classSessions.publicInfo(sessionId);
    }

    @PostMapping(value = "/qr", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    ResponseEntity<BiometricVerification.IdentifiedCheckin> qrCheckin(
            @RequestParam("session_id") UUID sessionId,
            @RequestParam("qr_code") String qrCode,
            @RequestParam(name = "student_id", required = false) String studentId,
            @RequestParam(name = "file", required = false) MultipartFile file,
            @RequestParam(name = "liveness_challenge_id", required = false) UUID challengeId,
            @RequestParam(name = "liveness_flash_order", required = false) String flashOrder,
            @RequestParam(name = "liveness_signature", required = false) String signature,
            @RequestParam(name = "liveness_observed_order", required = false) String observedOrder,
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            HttpServletRequest httpRequest) {
        rateLimiter.check("qr-checkin", httpRequest.getRemoteAddr(), sessionId.toString());
        if (file == null) throw new ApiError(400, "MISSING_FILE", "Gửi kèm ảnh khuôn mặt trực tiếp để điểm danh.");
        String resolvedStudent = studentAuth.tryDecodeStudentId(authorization).orElse(studentId);
        challenges.verifyAndConsume(challengeId, flashOrder, signature, observedOrder);
        var result = biometrics.verifyQrCheckin(sessionId, qrCode, resolvedStudent, file);
        return ResponseEntity.status(result.created() ? 201 : 200).body(result);
    }
}
