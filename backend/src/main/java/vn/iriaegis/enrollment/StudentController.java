package vn.iriaegis.enrollment;

import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;
import vn.iriaegis.auth.Sessions;
import vn.iriaegis.web.PageResult;

@RestController
@RequestMapping("/api/v1")
class StudentController {
    private final Students students;
    private final Sessions sessions;

    StudentController(Students students, Sessions sessions) {
        this.students = students;
        this.sessions = sessions;
    }

    record EnrollmentRequest(String studentId, String enrollmentStatus) {}
    record ResetPasswordRequest(String newPassword) {
        @Override public String toString() { return "ResetPasswordRequest[redacted]"; }
    }

    @GetMapping("/students")
    PageResult<Students.Student> list(@AuthenticationPrincipal Jwt token, @RequestParam(defaultValue = "50") int limit,
                                      @RequestParam(defaultValue = "0") int offset, @RequestParam(required = false) String q,
                                      @RequestParam(defaultValue = "student_id") String sort) {
        return students.list(sessions.requireReadyAccount(token), null, limit, offset, q, sort);
    }

    @GetMapping("/students/{id}")
    Students.Student detail(@AuthenticationPrincipal Jwt token, @PathVariable String id) {
        return students.detail(sessions.requireReadyAccount(token), id);
    }

    @PostMapping("/students")
    @ResponseStatus(HttpStatus.CREATED)
    Students.Student create(@AuthenticationPrincipal Jwt token, @RequestBody Students.Input request) {
        return students.create(sessions.requireReadyAccount(token), request);
    }

    @PutMapping("/students/{id}")
    Students.Student update(@AuthenticationPrincipal Jwt token, @PathVariable String id, @RequestBody JsonNode data) {
        return students.update(sessions.requireReadyAccount(token), id, data);
    }

    @PostMapping("/students/{id}/password")
    Map<String, String> resetPassword(@AuthenticationPrincipal Jwt token, @PathVariable String id,
                                      @RequestBody ResetPasswordRequest request) {
        students.resetPassword(sessions.requireReadyAccount(token), id, request == null ? null : request.newPassword());
        return Map.of("message", "Đã đặt lại mật khẩu điểm danh và đăng xuất mọi phiên cũ của sinh viên.");
    }

    @DeleteMapping("/students/{id}")
    Map<String, String> delete(@AuthenticationPrincipal Jwt token, @PathVariable String id) {
        students.delete(sessions.requireReadyAccount(token), id);
        return Map.of("message", "Đã xóa hồ sơ sinh viên.");
    }

    @GetMapping("/subjects/{subject}/students")
    PageResult<Students.Student> roster(@AuthenticationPrincipal Jwt token, @PathVariable String subject,
                         @RequestParam(defaultValue = "50") int limit, @RequestParam(defaultValue = "0") int offset,
                         @RequestParam(required = false) String q, @RequestParam(defaultValue = "student_id") String sort) {
        return students.list(sessions.requireReadyAccount(token), subject, limit, offset, q, sort);
    }

    @PostMapping("/subjects/{subject}/students")
    @ResponseStatus(HttpStatus.CREATED)
    Students.Membership enroll(@AuthenticationPrincipal Jwt token, @PathVariable String subject, @RequestBody EnrollmentRequest request) {
        return students.enroll(sessions.requireReadyAccount(token), subject, request.studentId(), request.enrollmentStatus());
    }

    @DeleteMapping("/subjects/{subject}/students/{student}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void remove(@AuthenticationPrincipal Jwt token, @PathVariable String subject, @PathVariable String student) {
        students.remove(sessions.requireReadyAccount(token), subject, student);
    }
}
