package vn.iriaegis.email;

import java.time.LocalDate;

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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.iriaegis.auth.Sessions;

@RestController
@RequestMapping("/api/v1/subjects/{subject}")
class EmailReportController {
    private final EmailRecipients recipients;
    private final ReportEmailJobs reportJobs;
    private final Sessions sessions;

    EmailReportController(EmailRecipients recipients, ReportEmailJobs reportJobs, Sessions sessions) {
        this.recipients = recipients;
        this.reportJobs = reportJobs;
        this.sessions = sessions;
    }

    record SendReportRequest(LocalDate dateFrom, LocalDate dateTo) {}

    @GetMapping("/email-recipients")
    EmailRecipients.ListResponse list(@AuthenticationPrincipal Jwt token, @PathVariable String subject) {
        return recipients.list(sessions.requireReadyAccount(token), subject);
    }

    @PostMapping("/email-recipients")
    @ResponseStatus(HttpStatus.CREATED)
    EmailRecipients.Recipient create(@AuthenticationPrincipal Jwt token, @PathVariable String subject,
                                     @RequestBody EmailRecipients.Input input) {
        return recipients.create(sessions.requireReadyAccount(token), subject, input);
    }

    @PutMapping("/email-recipients/{emailId}")
    EmailRecipients.Recipient update(@AuthenticationPrincipal Jwt token, @PathVariable String subject,
                                     @PathVariable long emailId, @RequestBody EmailRecipients.Input input) {
        return recipients.update(sessions.requireReadyAccount(token), subject, emailId, input);
    }

    @DeleteMapping("/email-recipients/{emailId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@AuthenticationPrincipal Jwt token, @PathVariable String subject, @PathVariable long emailId) {
        recipients.delete(sessions.requireReadyAccount(token), subject, emailId);
    }

    @PostMapping("/send-report")
    @ResponseStatus(HttpStatus.ACCEPTED)
    ReportEmailJobs.Accepted sendReport(@AuthenticationPrincipal Jwt token, @PathVariable String subject,
                                        @RequestBody(required = false) SendReportRequest request) {
        LocalDate from = request == null ? null : request.dateFrom();
        LocalDate to = request == null ? null : request.dateTo();
        return reportJobs.enqueue(sessions.requireReadyAccount(token), subject, from, to);
    }
}
