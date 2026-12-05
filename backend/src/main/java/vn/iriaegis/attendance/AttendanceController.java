package vn.iriaegis.attendance;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.HttpStatus;
import vn.iriaegis.auth.Sessions;
import vn.iriaegis.web.PageResult;

import static org.springframework.format.annotation.DateTimeFormat.ISO.DATE;

@RestController
@RequestMapping("/api/v1")
class AttendanceController {
    private final Attendance attendance;
    private final Sessions sessions;

    AttendanceController(Attendance attendance, Sessions sessions) {
        this.attendance = attendance;
        this.sessions = sessions;
    }

    @PostMapping("/attendance")
    ResponseEntity<Attendance.Receipt> record(@AuthenticationPrincipal Jwt token, @RequestBody Attendance.Input input) {
        var result = attendance.record(sessions.requireReadyAccount(token), input);
        return ResponseEntity.status(result.created() ? 201 : 200).body(result.receipt());
    }

    @GetMapping("/attendance")
    PageResult<Attendance.Receipt> daily(@AuthenticationPrincipal Jwt token, @RequestParam(name = "subject_id", required = false) String subject,
                                         @RequestParam(required = false) @DateTimeFormat(iso = DATE) LocalDate date,
                                         @RequestParam(defaultValue = "100") int limit, @RequestParam(defaultValue = "0") int offset) {
        return attendance.history(sessions.requireReadyAccount(token), subject, null, date, date, limit, offset, "-checkin_date");
    }

    @GetMapping("/checkins")
    PageResult<Attendance.Receipt> history(@AuthenticationPrincipal Jwt token, @RequestParam(name = "subject_id", required = false) String subject,
                            @RequestParam(name = "student_id", required = false) String student,
                            @RequestParam(name = "date_from", required = false) @DateTimeFormat(iso = DATE) LocalDate from,
                            @RequestParam(name = "date_to", required = false) @DateTimeFormat(iso = DATE) LocalDate to,
                            @RequestParam(defaultValue = "50") int limit, @RequestParam(defaultValue = "0") int offset,
                            @RequestParam(defaultValue = "-checkin_date") String sort) {
        return attendance.history(sessions.requireReadyAccount(token), subject, student, from, to, limit, offset, sort);
    }

    @DeleteMapping("/checkins/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@AuthenticationPrincipal Jwt token, @PathVariable long id) {
        attendance.delete(sessions.requireReadyAccount(token), id);
    }

    @GetMapping("/subjects/{subject}/attendance-summary")
    Attendance.Summary summary(@AuthenticationPrincipal Jwt token, @PathVariable String subject,
                                @RequestParam(name = "date_from", required = false) @DateTimeFormat(iso = DATE) LocalDate from,
                                @RequestParam(name = "date_to", required = false) @DateTimeFormat(iso = DATE) LocalDate to) {
        return attendance.summary(sessions.requireReadyAccount(token), subject, from, to);
    }
}
