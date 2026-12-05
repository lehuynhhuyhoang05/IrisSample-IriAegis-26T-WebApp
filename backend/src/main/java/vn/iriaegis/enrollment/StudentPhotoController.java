package vn.iriaegis.enrollment;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import vn.iriaegis.auth.Sessions;

@RestController
@RequestMapping("/api/v1/students/{id}")
class StudentPhotoController {
    private final StudentPhotos photos;
    private final Sessions sessions;

    StudentPhotoController(StudentPhotos photos, Sessions sessions) {
        this.photos = photos;
        this.sessions = sessions;
    }

    @GetMapping("/photo")
    ResponseEntity<byte[]> get(@AuthenticationPrincipal Jwt token, @PathVariable String id) {
        var photo = photos.get(sessions.requireReadyAccount(token), id);
        return ResponseEntity.ok().contentType(photo.contentType()).cacheControl(CacheControl.noStore())
                .body(photo.bytes());
    }

    @PostMapping(value = "/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    Map<String, Object> upload(@AuthenticationPrincipal Jwt token, @PathVariable String id,
                               @RequestParam MultipartFile file) {
        var enrollment = photos.save(sessions.requireReadyAccount(token), id, file);
        var response = new LinkedHashMap<String, Object>();
        response.put("message", enrollment.faceEnrolled()
                ? "Đã lưu ảnh và đăng ký mẫu khuôn mặt."
                : "Đã lưu ảnh.");
        response.put("face_enrolled", enrollment.faceEnrolled());
        if (enrollment.modelVersion() != null) response.put("model_version", enrollment.modelVersion());
        if (enrollment.warning() != null) response.put("face_warning", enrollment.warning());
        return response;
    }

    @PostMapping("/face/unlock")
    Map<String, Object> unlockFace(@AuthenticationPrincipal Jwt token, @PathVariable String id) {
        photos.unlockFace(sessions.requireReadyAccount(token), id);
        return Map.of("message", "Đã mở khóa để sinh viên có thể tự đăng ký lại khuôn mặt.", "face_locked", false);
    }
}
