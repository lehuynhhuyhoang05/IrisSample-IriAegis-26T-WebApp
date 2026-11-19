package vn.iriaegis.enrollment;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.apache.commons.csv.CSVRecord;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import tools.jackson.databind.json.JsonMapper;
import vn.iriaegis.auth.Account;
import vn.iriaegis.auth.Accounts;
import vn.iriaegis.catalog.Subjects;
import vn.iriaegis.web.ApiError;

@Service
class StudentCsvJobs {
    private final JdbcClient db;
    private final Students students;
    private final Subjects subjects;
    private final Accounts accounts;
    private final CsvPayload payloads;
    private final JsonMapper json;

    StudentCsvJobs(JdbcClient db, Students students, Subjects subjects, Accounts accounts,
                   CsvPayload payloads, JsonMapper json) {
        this.db = db;
        this.students = students;
        this.subjects = subjects;
        this.accounts = accounts;
        this.payloads = payloads;
        this.json = json;
    }

    record Accepted(UUID jobId, String status, String message) {}
    record Result(String type, int totalRows, int imported, int updated, int skipped, List<String> errors) {}
    record Job(UUID jobId, String status, OffsetDateTime createdAt, OffsetDateTime endedAt, Result result, String error) {}
    private record Pending(UUID id, String owner, String subject, byte[] payload) {}

    Accepted enqueue(Account actor, String type, String defaultSubject, MultipartFile file) {
        if (!type.isBlank() && !type.equals("students")) {
            throw ApiError.invalid("Bản Java hiện hỗ trợ nhập CSV sinh viên.");
        }
        if (file.isEmpty()) throw new ApiError(400, "MISSING_FILE", "Chọn tệp CSV có dữ liệu.");
        if (file.getSize() > 1_000_000) throw ApiError.invalid("CSV tối đa 1 MB.");
        String subject = defaultSubject == null || defaultSubject.isBlank() ? null : defaultSubject.strip();
        if (subject != null) subjects.checkAccess(actor, subject, false);
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException error) {
            throw ApiError.invalid("Không đọc được tệp CSV.");
        }
        StudentCsv.parse(bytes);
        UUID id = UUID.randomUUID();
        try {
            db.sql("""
                    INSERT INTO student_csv_job (id, admin_id, default_subject, payload)
                    VALUES (:id, :actor, :subject, :payload)
                    """).param("id", id).param("actor", actor.adminId()).param("subject", subject, Types.VARCHAR)
                    .param("payload", payloads.encrypt(bytes)).update();
        } catch (GeneralSecurityException error) {
            throw new IllegalStateException("Cannot encrypt CSV job", error);
        }
        return new Accepted(id, "queued", "Đã đưa CSV vào hàng đợi.");
    }

    Job get(Account actor, UUID id) {
        return db.sql("""
                SELECT id, created_at, ended_at, result_json, error
                FROM student_csv_job WHERE id = :id AND admin_id = :owner
                """).param("id", id).param("owner", actor.adminId()).query((row, index) -> {
                    var ended = row.getObject("ended_at", OffsetDateTime.class);
                    var result = row.getString("result_json");
                    var error = row.getString("error");
                    String status = ended == null ? "queued" : error == null ? "finished" : "failed";
                    return new Job(id, status, row.getObject("created_at", OffsetDateTime.class), ended,
                            result == null ? null : json.readValue(result, Result.class), error);
                }).optional().orElseThrow(() -> new ApiError(404, "NOT_FOUND", "Không tìm thấy tác vụ."));
    }

    @Scheduled(fixedDelay = 1000)
    @Transactional
    public void runNext() {
        var pending = db.sql("""
                SELECT * FROM student_csv_job WHERE ended_at IS NULL
                ORDER BY created_at, id LIMIT 1 FOR UPDATE SKIP LOCKED
                """).query((row, index) -> new Pending(row.getObject("id", UUID.class),
                row.getString("admin_id"), row.getString("default_subject"), row.getBytes("payload"))).optional();
        if (pending.isEmpty()) return;
        var job = pending.orElseThrow();
        var actor = accounts.get(job.owner());
        if (actor.isFirstLogin() == 1) {
            finish(job.id(), null, "Tài khoản cần đổi mật khẩu trước khi nhập.");
            return;
        }
        List<CSVRecord> rows;
        try {
            rows = StudentCsv.parse(payloads.decrypt(job.payload()));
        } catch (GeneralSecurityException | ApiError failure) {
            finish(job.id(), null, "Không đọc được dữ liệu trong hàng đợi. Vui lòng gửi lại tệp.");
            return;
        }
        var errors = new ArrayList<String>();
        int imported = 0;
        for (var row : rows) {
            try {
                importRow(actor, job.subject(), row);
                imported++;
            } catch (ApiError error) {
                errors.add("Bản ghi " + row.getRecordNumber() + ": " + error.getMessage());
            }
        }
        finish(job.id(), new Result("students", rows.size(), imported, 0, rows.size() - imported, errors), null);
    }

    private void importRow(Account actor, String defaultSubject, CSVRecord row) {
        if (!row.isConsistent()) throw ApiError.invalid("Số cột không khớp tiêu đề.");
        if (StudentCsv.value(row, "photo_path") != null) {
            throw ApiError.invalid("Tải ảnh lên sau khi tạo sinh viên.");
        }
        String subject = StudentCsv.value(row, "subject_id");
        if (defaultSubject != null) {
            if (subject != null && !subject.equals(defaultSubject)) throw ApiError.invalid("Mã môn khác môn đã chọn.");
            subject = defaultSubject;
        }
        if (!actor.isSuperAdmin() && subject == null) throw ApiError.invalid("Chọn môn ghi danh cho sinh viên.");
        students.create(actor, new Students.Input(StudentCsv.value(row, "student_id"), StudentCsv.value(row, "full_name"),
                StudentCsv.value(row, "email"), StudentCsv.value(row, "phone"), StudentCsv.value(row, "checkin_password"),
                subject, StudentCsv.value(row, "class_name")));
    }

    private void finish(UUID id, Result result, String error) {
        db.sql("""
                UPDATE student_csv_job SET ended_at = now(), payload = NULL, result_json = :result, error = :error
                WHERE id = :id
                """).param("id", id).param("result", result == null ? null : json.writeValueAsString(result), Types.VARCHAR)
                .param("error", error, Types.VARCHAR).update();
    }
}
