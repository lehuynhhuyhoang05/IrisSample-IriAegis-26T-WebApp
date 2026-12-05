package vn.iriaegis.jobs;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.iriaegis.auth.Account;
import vn.iriaegis.auth.Sessions;
import vn.iriaegis.web.ApiError;

@RestController
@RequestMapping("/api/v1/jobs")
class JobController {
    private final List<JobSource> sources;
    private final Sessions sessions;

    JobController(List<JobSource> sources, Sessions sessions) {
        this.sources = sources;
        this.sessions = sessions;
    }

    @GetMapping("/{id}")
    JobView get(@AuthenticationPrincipal Jwt token, @PathVariable UUID id) {
        Account actor = sessions.requireReadyAccount(token);
        for (JobSource source : sources) {
            Optional<JobView> found = source.findJob(actor, id);
            if (found.isPresent()) return found.orElseThrow();
        }
        throw new ApiError(404, "NOT_FOUND", "Không tìm thấy tác vụ.");
    }
}
