package vn.iriaegis.enrollment;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import vn.iriaegis.auth.Sessions;
import vn.iriaegis.web.ApiError;

@RestController
@RequestMapping("/api/v1")
class StudentCsvController {
    private final StudentCsvJobs jobs;
    private final Sessions sessions;

    StudentCsvController(StudentCsvJobs jobs, Sessions sessions) {
        this.jobs = jobs;
        this.sessions = sessions;
    }

    @PostMapping(value = "/import/csv", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.ACCEPTED)
    StudentCsvJobs.Accepted enqueue(@AuthenticationPrincipal Jwt token, @RequestParam(defaultValue = "students") String type,
                                    @RequestParam(name = "subject_id", required = false) String subject,
                                    @RequestParam(required = false) MultipartFile file) {
        if (file == null) throw new ApiError(400, "MISSING_FILE", "Chọn tệp CSV có dữ liệu.");
        return jobs.enqueue(sessions.requireReadyAccount(token), type, subject, file);
    }

    @GetMapping("/jobs/{id}")
    StudentCsvJobs.Job get(@AuthenticationPrincipal Jwt token, @PathVariable UUID id) {
        return jobs.get(sessions.requireReadyAccount(token), id);
    }
}
