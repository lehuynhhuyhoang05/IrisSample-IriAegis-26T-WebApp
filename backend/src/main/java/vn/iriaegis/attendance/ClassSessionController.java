package vn.iriaegis.attendance;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.iriaegis.auth.Sessions;

@RestController
@RequestMapping("/api/v1/sessions")
class ClassSessionController {
    private final ClassSessions classSessions;
    private final Sessions sessions;

    ClassSessionController(ClassSessions classSessions, Sessions sessions) {
        this.classSessions = classSessions;
        this.sessions = sessions;
    }

    record OpenRequest(String subjectId, Integer lateAfterMinutes) {}

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ClassSessions.SessionView open(@AuthenticationPrincipal Jwt token, @RequestBody OpenRequest request) {
        return classSessions.open(sessions.requireReadyAccount(token),
                request.subjectId(), request.lateAfterMinutes());
    }

    @GetMapping("/active")
    Map<String, Object> active(@AuthenticationPrincipal Jwt token, @RequestParam("subject_id") String subjectId) {
        var found = classSessions.active(sessions.requireReadyAccount(token), subjectId);
        var out = new LinkedHashMap<String, Object>();
        out.put("active", found.isPresent());
        out.put("session", found.orElse(null));
        return out;
    }

    @PostMapping("/{id}/close")
    ClassSessions.SessionView close(@AuthenticationPrincipal Jwt token, @PathVariable UUID id) {
        return classSessions.close(sessions.requireReadyAccount(token), id);
    }
}
