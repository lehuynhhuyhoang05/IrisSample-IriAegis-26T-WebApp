package vn.iriaegis.email;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.iriaegis.auth.Account;
import vn.iriaegis.catalog.Subjects;
import vn.iriaegis.web.ApiError;

@Service
class EmailRecipients {
    private final JdbcClient db;
    private final Subjects subjects;

    EmailRecipients(JdbcClient db, Subjects subjects) {
        this.db = db;
        this.subjects = subjects;
    }

    record Recipient(long emailId, UUID uuid, String subjectId, String emailAddress, String recipientName,
                     LocalDate addedDate, boolean isSelected, OffsetDateTime updatedAt) {}
    record ListResponse(List<Recipient> items) {}
    record Input(String emailAddress, String recipientName, Boolean isSelected) {}

    @Transactional(readOnly = true)
    ListResponse list(Account actor, String subjectId) {
        subjects.checkAccess(actor, subjectId, false);
        List<Recipient> items = db.sql("""
                SELECT * FROM email_recipient
                WHERE subject_id = :subject AND deleted_at IS NULL
                ORDER BY email_id ASC
                """).param("subject", subjectId).query(EmailRecipients::read).list();
        return new ListResponse(items);
    }

    @Transactional
    Recipient create(Account actor, String subjectId, Input input) {
        subjects.checkAccess(actor, subjectId, true);
        String email = requiredEmail(input.emailAddress());
        String name = optional(input.recipientName(), 200);
        boolean selected = input.isSelected() == null || input.isSelected();
        return db.sql("""
                INSERT INTO email_recipient (uuid, subject_id, email_address, recipient_name, is_selected)
                VALUES (:uuid, :subject, :email, :name, :selected)
                ON CONFLICT (subject_id, lower(email_address)) WHERE deleted_at IS NULL DO NOTHING
                RETURNING *
                """).param("uuid", UUID.randomUUID()).param("subject", subjectId)
                .param("email", email).param("name", name, Types.VARCHAR).param("selected", selected)
                .query(EmailRecipients::read).optional()
                .orElseThrow(EmailRecipients::duplicate);
    }

    @Transactional
    Recipient update(Account actor, String subjectId, long emailId, Input input) {
        subjects.checkAccess(actor, subjectId, true);
        Recipient current = db.sql("""
                SELECT * FROM email_recipient
                WHERE email_id = :id AND subject_id = :subject AND deleted_at IS NULL FOR UPDATE
                """).param("id", emailId).param("subject", subjectId).query(EmailRecipients::read).optional()
                .orElseThrow(EmailRecipients::missing);
        String email = input.emailAddress() == null ? current.emailAddress() : requiredEmail(input.emailAddress());
        String name = input.recipientName() == null ? current.recipientName() : optional(input.recipientName(), 200);
        boolean selected = input.isSelected() == null ? current.isSelected() : input.isSelected();
        try {
            return db.sql("""
                    UPDATE email_recipient
                    SET email_address = :email, recipient_name = :name, is_selected = :selected, updated_at = now()
                    WHERE email_id = :id AND subject_id = :subject AND deleted_at IS NULL
                    RETURNING *
                    """).param("id", emailId).param("subject", subjectId).param("email", email)
                    .param("name", name, Types.VARCHAR).param("selected", selected)
                    .query(EmailRecipients::read).single();
        } catch (DuplicateKeyException conflict) {
            throw duplicate();
        }
    }

    @Transactional
    void delete(Account actor, String subjectId, long emailId) {
        subjects.checkAccess(actor, subjectId, true);
        int changed = db.sql("""
                UPDATE email_recipient SET deleted_at = now(), updated_at = now()
                WHERE email_id = :id AND subject_id = :subject AND deleted_at IS NULL
                """).param("id", emailId).param("subject", subjectId).update();
        if (changed == 0) throw missing();
    }

    List<String> selectedEmails(String subjectId) {
        return db.sql("""
                SELECT email_address FROM email_recipient
                WHERE subject_id = :subject AND deleted_at IS NULL AND is_selected = true
                ORDER BY email_id ASC
                """).param("subject", subjectId).query(String.class).list();
    }

    private static String requiredEmail(String value) {
        String email = optional(value, 254);
        if (email == null || !email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) {
            throw ApiError.invalid("Nhập địa chỉ email người nhận hợp lệ.");
        }
        return email;
    }

    private static String optional(String value, int maxLength) {
        if (value == null || value.isBlank()) return null;
        String stripped = value.strip();
        if (stripped.length() > maxLength) throw ApiError.invalid("Thông tin người nhận vượt độ dài cho phép.");
        return stripped;
    }

    private static ApiError duplicate() {
        return new ApiError(409, "DUPLICATE", "Email đã có trong danh sách nhận báo cáo của môn này.");
    }

    private static ApiError missing() {
        return new ApiError(404, "NOT_FOUND", "Không tìm thấy người nhận báo cáo.");
    }

    private static Recipient read(ResultSet row, int index) throws SQLException {
        return new Recipient(row.getLong("email_id"), row.getObject("uuid", UUID.class),
                row.getString("subject_id"), row.getString("email_address"), row.getString("recipient_name"),
                row.getObject("added_date", LocalDate.class), row.getBoolean("is_selected"),
                row.getObject("updated_at", OffsetDateTime.class));
    }
}
