package vn.iriaegis.auth;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.iriaegis.web.PageResult;

@RestController
class AdminController {
    private final Accounts accounts;
    private final Sessions sessions;

    AdminController(Accounts accounts, Sessions sessions) {
        this.accounts = accounts;
        this.sessions = sessions;
    }

    @PostMapping("/api/v1/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    Account register(@AuthenticationPrincipal Jwt token, @RequestBody Accounts.Registration input) {
        return accounts.register(sessions.requireReadyAccount(token), input);
    }

    @GetMapping("/api/v1/admins")
    PageResult<Account> list(@AuthenticationPrincipal Jwt token,
                             @RequestParam(defaultValue = "50") int limit,
                             @RequestParam(defaultValue = "0") int offset,
                             @RequestParam(required = false) String q,
                             @RequestParam(required = false) String role,
                             @RequestParam(defaultValue = "admin_id") String sort) {
        return accounts.list(sessions.requireReadyAccount(token), limit, offset, q, role, sort);
    }

    @GetMapping("/api/v1/admins/{id}")
    Account detail(@AuthenticationPrincipal Jwt token, @PathVariable String id) {
        return accounts.detail(sessions.requireReadyAccount(token), id);
    }
}
