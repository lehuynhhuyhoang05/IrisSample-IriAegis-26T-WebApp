package vn.iriaegis.catalog;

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
@RequestMapping("/api/v1/subjects")
class SubjectController {
    private final Subjects subjects;
    private final Sessions sessions;

    SubjectController(Subjects subjects, Sessions sessions) {
        this.subjects = subjects;
        this.sessions = sessions;
    }

    @GetMapping
    PageResult<Subject> list(@AuthenticationPrincipal Jwt token,
                       @RequestParam(defaultValue = "50") int limit,
                       @RequestParam(defaultValue = "0") int offset,
                       @RequestParam(required = false) String q,
                       @RequestParam(required = false) String status,
                       @RequestParam(name = "instructor_id", required = false) String instructor,
                       @RequestParam(defaultValue = "subject_id") String sort) {
        return subjects.list(sessions.requireReadyAccount(token), limit, offset, q, status, instructor, sort);
    }

    @GetMapping("/{id}")
    Subject get(@AuthenticationPrincipal Jwt token, @PathVariable String id) {
        return subjects.get(sessions.requireReadyAccount(token), id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Subject create(@AuthenticationPrincipal Jwt token, @RequestBody JsonNode body) {
        return subjects.create(sessions.requireReadyAccount(token), body);
    }

    @PutMapping("/{id}")
    Subject update(@AuthenticationPrincipal Jwt token, @PathVariable String id, @RequestBody JsonNode body) {
        return subjects.update(sessions.requireReadyAccount(token), id, body);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@AuthenticationPrincipal Jwt token, @PathVariable String id) {
        subjects.delete(sessions.requireReadyAccount(token), id);
    }
}
