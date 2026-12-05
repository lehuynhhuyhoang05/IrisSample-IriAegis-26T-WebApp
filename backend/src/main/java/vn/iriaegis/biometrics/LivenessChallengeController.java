package vn.iriaegis.biometrics;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/liveness")
class LivenessChallengeController {
    private final LivenessChallengeService challenges;

    LivenessChallengeController(LivenessChallengeService challenges) {
        this.challenges = challenges;
    }

    @PostMapping("/challenge")
    @ResponseStatus(HttpStatus.CREATED)
    LivenessChallengeService.IssuedChallenge issue(HttpServletRequest request) {
        return challenges.issue(request.getRemoteAddr());
    }
}
