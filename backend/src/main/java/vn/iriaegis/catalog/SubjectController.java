package vn.iriaegis.catalog;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.iriaegis.auth.Sessions;

@RestController
class SubjectController {
    private final Subjects subjects;
    private final Sessions sessions;

    SubjectController(Subjects subjects, Sessions sessions) {
        this.subjects = subjects;
        this.sessions = sessions;
    }

    @GetMapping("/api/v1/subjects")
    Subjects.Page list(@AuthenticationPrincipal Jwt token,
                       @RequestParam(defaultValue = "50") int limit,
                       @RequestParam(defaultValue = "0") int offset,
                       @RequestParam(required = false) String q,
                       @RequestParam(required = false) String status,
                       @RequestParam(name = "instructor_id", required = false) String instructor,
                       @RequestParam(defaultValue = "subject_id") String sort) {
        return subjects.list(sessions.requireAccount(token), limit, offset, q, status, instructor, sort);
    }
}
