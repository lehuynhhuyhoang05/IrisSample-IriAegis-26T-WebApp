package vn.iriaegis.email;

import java.nio.charset.StandardCharsets;
import java.sql.Types;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;
import vn.iriaegis.attendance.Attendance;
import vn.iriaegis.auth.Account;
import vn.iriaegis.auth.Accounts;
import vn.iriaegis.catalog.Subject;
import vn.iriaegis.catalog.Subjects;
import vn.iriaegis.jobs.JobSource;
import vn.iriaegis.jobs.JobView;
import vn.iriaegis.web.ApiError;

@Service
class ReportEmailJobs implements JobSource {
    private static final Logger LOG = LoggerFactory.getLogger(ReportEmailJobs.class);
    private static final DateTimeFormatter VI_DATE = DateTimeFormatter.ofPattern("dd/MM/uuuu");

    private final JdbcClient db;
    private final Subjects subjects;
    private final Accounts accounts;
    private final Attendance attendance;
    private final EmailRecipients recipients;
    private final ObjectProvider<JavaMailSender> mail;
    private final JsonMapper json;
    private final String fromAddress;

    ReportEmailJobs(JdbcClient db, Subjects subjects, Accounts accounts, Attendance attendance,
                    EmailRecipients recipients, ObjectProvider<JavaMailSender> mail, JsonMapper json,
                    @Value("${iriaegis.auth.reset-from:}") String fromAddress) {
        this.db = db;
        this.subjects = subjects;
        this.accounts = accounts;
        this.attendance = attendance;
        this.recipients = recipients;
        this.mail = mail;
        this.json = json;
        this.fromAddress = fromAddress == null ? "" : fromAddress.strip();
    }

    record Accepted(UUID jobId, String status, String message) {}
    record Result(String type, String subjectId, int totalRecipients, int sent, int failed, List<String> errors) {}
    private record Pending(UUID id, String owner, String subjectId, LocalDate from, LocalDate to, String recipientsJson) {}

    @Transactional
    Accepted enqueue(Account actor, String subjectId, LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw ApiError.invalid("Ngày bắt đầu phải trước hoặc bằng ngày kết thúc.");
        }
        if (mail.getIfAvailable() == null || fromAddress.isBlank()) {
            throw new ApiError(503, "MAIL_UNAVAILABLE", "Dịch vụ gửi email báo cáo chưa được cấu hình.");
        }
        subjects.checkAccess(actor, subjectId, false);
        List<String> selected = recipients.selectedEmails(subjectId);
        if (selected.isEmpty()) {
            throw ApiError.invalid("Chọn ít nhất một người nhận báo cáo trước khi gửi.");
        }
        UUID id = UUID.randomUUID();
        db.sql("""
                INSERT INTO report_email_job (id, admin_id, subject_id, date_from, date_to, recipients_json)
                VALUES (:id, :actor, :subject, :dateFrom, :dateTo, :recipients)
                """).param("id", id).param("actor", actor.adminId()).param("subject", subjectId)
                .param("dateFrom", from, Types.DATE).param("dateTo", to, Types.DATE)
                .param("recipients", json.writeValueAsString(selected)).update();
        return new Accepted(id, "queued", "Đã đưa yêu cầu gửi báo cáo vào hàng đợi.");
    }

    @Override
    public Optional<JobView> findJob(Account actor, UUID id) {
        return db.sql("""
                SELECT id, created_at, ended_at, result_json, error
                FROM report_email_job WHERE id = :id AND admin_id = :owner
                """).param("id", id).param("owner", actor.adminId()).query((row, index) -> {
                    var ended = row.getObject("ended_at", OffsetDateTime.class);
                    var result = row.getString("result_json");
                    var error = row.getString("error");
                    String status = ended == null ? "queued" : error == null ? "finished" : "failed";
                    return new JobView(id, status, row.getObject("created_at", OffsetDateTime.class), ended,
                            result == null ? null : json.readValue(result, Result.class), error);
                }).optional();
    }

    @Scheduled(fixedDelay = 1000)
    @Transactional
    public void runNext() {
        var pending = db.sql("""
                SELECT id, admin_id, subject_id, date_from, date_to, recipients_json
                FROM report_email_job WHERE ended_at IS NULL
                ORDER BY created_at, id LIMIT 1 FOR UPDATE SKIP LOCKED
                """).query((row, index) -> new Pending(
                row.getObject("id", UUID.class), row.getString("admin_id"), row.getString("subject_id"),
                row.getObject("date_from", LocalDate.class), row.getObject("date_to", LocalDate.class),
                row.getString("recipients_json"))).optional();
        if (pending.isEmpty()) return;
        var job = pending.orElseThrow();
        JavaMailSender sender = mail.getIfAvailable();
        if (sender == null || fromAddress.isBlank()) {
            finish(job.id(), null, "Dịch vụ gửi email chưa được cấu hình.");
            return;
        }
        Account actor;
        Subject subject;
        Attendance.Summary summary;
        try {
            actor = accounts.get(job.owner());
            if (actor.isFirstLogin() == 1) {
                finish(job.id(), null, "Tài khoản cần đổi mật khẩu trước khi gửi báo cáo.");
                return;
            }
            subject = subjects.get(actor, job.subjectId());
            summary = attendance.summary(actor, job.subjectId(), job.from(), job.to());
        } catch (ApiError failure) {
            finish(job.id(), null, failure.getMessage());
            return;
        }

        List<String> targets = json.readValue(job.recipientsJson(), new TypeReference<>() {});
        String title = "Báo cáo điểm danh " + subject.subjectId() + " - " + subject.subjectName();
        String body = buildBody(subject, summary, job.from(), job.to());
        byte[] csvBytes = buildCsv(summary).getBytes(StandardCharsets.UTF_8);
        String filename = "bao-cao-" + subject.subjectId().replaceAll("[^A-Za-z0-9._-]", "_") + ".csv";

        int sent = 0;
        var errors = new ArrayList<String>();
        for (String to : targets) {
            try {
                deliver(sender, to, title, body, filename, csvBytes);
                sent++;
            } catch (MailException | MessagingException failure) {
                LOG.warn("Attendance report delivery failed ({})", failure.getClass().getSimpleName());
                errors.add(to + ": không gửi được email.");
            }
        }
        var result = new Result("email_report", subject.subjectId(), targets.size(), sent, errors.size(), errors);
        String fatal = sent == 0 && !errors.isEmpty() ? "Không gửi được email báo cáo. Kiểm tra cấu hình SMTP và thử lại." : null;
        finish(job.id(), result, fatal);
    }

    private void deliver(JavaMailSender sender, String to, String title, String body, String filename, byte[] csv)
            throws MessagingException {
        MimeMessage mime = sender.createMimeMessage();
        if (mime != null) {
            var helper = new MimeMessageHelper(mime, true, StandardCharsets.UTF_8.name());
            helper.setFrom(fromAddress);
            helper.setTo(to);
            helper.setSubject(title);
            helper.setText(body, false);
            helper.addAttachment(filename, new ByteArrayResource(csv), "text/csv; charset=UTF-8");
            sender.send(mime);
            return;
        }
        var simple = new SimpleMailMessage();
        simple.setFrom(fromAddress);
        simple.setTo(to);
        simple.setSubject(title);
        simple.setText(body);
        sender.send(simple);
    }

    private static String buildBody(Subject subject, Attendance.Summary summary, LocalDate from, LocalDate to) {
        long present = summary.items().stream().mapToLong(Attendance.StudentTotal::presentCount).sum();
        long absent = summary.items().stream().mapToLong(Attendance.StudentTotal::absentCount).sum();
        String range = (from == null ? "Từ đầu" : VI_DATE.format(from)) + " đến " + (to == null ? "hiện tại" : VI_DATE.format(to));
        return """
                Báo cáo điểm danh IriAegis
                Môn học: %s (%s)
                Khoảng thời gian: %s
                Số ngày có bản ghi: %d
                Sinh viên ghi danh: %d
                Tổng lượt có mặt: %d · Tổng lượt vắng: %d

                Chi tiết từng sinh viên được đính kèm trong tệp CSV.
                """.formatted(subject.subjectName(), subject.subjectId(), range,
                summary.totalSessions(), summary.items().size(), present, absent);
    }

    static String buildCsv(Attendance.Summary summary) {
        var out = new StringBuilder("\uFEFF");
        appendRow(out, List.of("Mã SV", "Họ tên", "Có mặt", "Vắng", "Tỷ lệ %"));
        for (var item : summary.items()) {
            appendRow(out, List.of(
                    item.studentId(),
                    item.fullName() == null ? "" : item.fullName(),
                    Long.toString(item.presentCount()),
                    Long.toString(item.absentCount()),
                    Long.toString(Math.round(item.attendanceRate() * 100))));
        }
        return out.toString();
    }

    private static void appendRow(StringBuilder out, List<String> cells) {
        for (int i = 0; i < cells.size(); i++) {
            if (i > 0) out.append(',');
            String value = cells.get(i) == null ? "" : cells.get(i);
            String trimmed = value.stripLeading();
            if ((!trimmed.isEmpty() && "=+-@".indexOf(trimmed.charAt(0)) >= 0)
                    || (!value.isEmpty() && (value.charAt(0) == '\t' || value.charAt(0) == '\r'))) {
                value = "'" + value;
            }
            out.append('"').append(value.replace("\"", "\"\"")).append('"');
        }
        out.append("\r\n");
    }

    private void finish(UUID id, Result result, String error) {
        db.sql("""
                UPDATE report_email_job SET ended_at = now(), result_json = :result, error = :error
                WHERE id = :id
                """).param("id", id)
                .param("result", result == null ? null : json.writeValueAsString(result), Types.VARCHAR)
                .param("error", error, Types.VARCHAR).update();
    }
}
