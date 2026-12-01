package vn.iriaegis.biometrics;

import java.time.LocalDate;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import vn.iriaegis.auth.Sessions;
import vn.iriaegis.web.ApiError;

@RestController
@RequestMapping("/api/v1/attendance")
class BiometricAttendanceController {
    private final BiometricVerification verification;
    private final LivenessChallengeService challenges;
    private final Sessions sessions;

    BiometricAttendanceController(BiometricVerification verification,
                                LivenessChallengeService challenges,
                                Sessions sessions) {
        this.verification = verification;
        this.challenges = challenges;
        this.sessions = sessions;
    }

    record StartSessionRequest(String studentId, String subjectId, LocalDate checkinDate) {}

    @PostMapping("/verify-session")
    @ResponseStatus(HttpStatus.CREATED)
    BiometricVerification.SessionIssued startSession(@AuthenticationPrincipal Jwt token,
                                                     @RequestBody StartSessionRequest request) {
        return verification.startSession(sessions.requireReadyAccount(token),
                request.studentId(), request.subjectId(), request.checkinDate());
    }

    @PostMapping(value = "/verify", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    ResponseEntity<BiometricVerification.VerifiedCheckin> verify(
            @AuthenticationPrincipal Jwt token,
            @RequestParam("session_id") UUID sessionId,
            @RequestParam(name = "file", required = false) MultipartFile file,
            @RequestParam(name = "liveness_challenge_id", required = false) UUID challengeId,
            @RequestParam(name = "liveness_flash_order", required = false) String flashOrder,
            @RequestParam(name = "liveness_signature", required = false) String signature,
            @RequestParam(name = "liveness_observed_order", required = false) String observedOrder) {
        if (file == null) throw new ApiError(400, "MISSING_FILE", "Gửi kèm ảnh khuôn mặt cần xác thực.");
        var actor = sessions.requireReadyAccount(token);
        challenges.verifyAndConsume(challengeId, flashOrder, signature, observedOrder);
        var result = verification.verifyAndRecord(actor, sessionId, file);
        return ResponseEntity.status(result.created() ? 201 : 200).body(result);
    }

    @PostMapping(value = "/identify", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    ResponseEntity<BiometricVerification.IdentifiedCheckin> identify(
            @AuthenticationPrincipal Jwt token,
            @RequestParam("subject_id") String subjectId,
            @RequestParam(name = "class_session_id", required = false) UUID classSessionId,
            @RequestParam(name = "file", required = false) MultipartFile file,
            @RequestParam(name = "liveness_challenge_id", required = false) UUID challengeId,
            @RequestParam(name = "liveness_flash_order", required = false) String flashOrder,
            @RequestParam(name = "liveness_signature", required = false) String signature,
            @RequestParam(name = "liveness_observed_order", required = false) String observedOrder) {
        if (file == null) throw new ApiError(400, "MISSING_FILE", "Gửi kèm ảnh khuôn mặt để nhận diện.");
        var actor = sessions.requireReadyAccount(token);
        challenges.verifyAndConsume(challengeId, flashOrder, signature, observedOrder);
        var result = verification.identifyAndRecord(actor, subjectId, classSessionId, file);
        return ResponseEntity.status(result.created() ? 201 : 200).body(result);
    }
}
