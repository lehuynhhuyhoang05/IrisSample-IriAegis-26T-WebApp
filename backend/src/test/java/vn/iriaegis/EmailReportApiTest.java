package vn.iriaegis;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;

import jakarta.mail.Multipart;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import tools.jackson.databind.JsonNode;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EmailReportApiTest extends AbstractApiTest {
    @Test
    void emailRecipientsFollowScopeAndReportJobSendsCsvAttachment() throws Exception {
        String password = demoPassword();
        String teacher = login("DEMO-01", password);
        String other = login("DEMO-02", password);
        String subjectId = "IT-MAIL-" + UUID.randomUUID();
        String studentId = "IT-SV-" + UUID.randomUUID();
        String base = "/subjects/" + subjectId + "/email-recipients";
        UUID jobId = null;
        when(mail.createMimeMessage()).thenAnswer(invocation -> new MimeMessage((Session) null));
        try {
            send("POST", "/subjects", Map.of("subject_id", subjectId, "subject_name", "Môn gửi báo cáo"), teacher, 201);
            send("POST", "/students", Map.of("student_id", studentId, "full_name", "=Nguy hiểm", "subject_id", subjectId), teacher, 201);
            send("POST", "/attendance", Map.of("student_id", studentId, "subject_id", subjectId,
                    "uuid", UUID.randomUUID().toString(), "checkin_date", "2026-11-25", "checkin_time", "08:00:00"), teacher, 201);

            send("GET", base, null, other, 403);
            send("POST", base, Map.of("email_address", "bad-email"), teacher, 422);
            send("POST", "/subjects/" + subjectId + "/send-report", Map.of(), teacher, 422);
            send("POST", "/subjects/" + subjectId + "/send-report",
                    Map.of("date_from", "2026-11-26", "date_to", "2026-11-25"), teacher, 422);

            JsonNode primary = send("POST", base,
                    Map.of("email_address", "daotao@example.test", "recipient_name", "Phòng đào tạo", "is_selected", true), teacher, 201);
            long primaryId = primary.get("email_id").asLong();
            send("POST", base, Map.of("email_address", "DAOTAO@example.test"), teacher, 409);
            JsonNode muted = send("POST", base,
                    Map.of("email_address", "cc@example.test", "recipient_name", "Không chọn", "is_selected", false), teacher, 201);
            long mutedId = muted.get("email_id").asLong();
            send("PUT", base + "/" + mutedId,
                    Map.of("email_address", "cc@example.test", "recipient_name", "Đã sửa", "is_selected", false), other, 403);
            JsonNode updated = send("PUT", base + "/" + mutedId,
                    Map.of("email_address", "cc@example.test", "recipient_name", "Đã sửa", "is_selected", false), teacher, 200);
            assertThat(updated.get("recipient_name").asString()).isEqualTo("Đã sửa");
            assertThat(send("GET", base, null, teacher, 200).get("items").size()).isEqualTo(2);

            send("POST", "/subjects/" + subjectId + "/send-report", Map.of(), other, 403);
            JsonNode accepted = send("POST", "/subjects/" + subjectId + "/send-report",
                    Map.of("date_from", "2026-11-25", "date_to", "2026-11-25"), teacher, 202);
            jobId = UUID.fromString(accepted.get("job_id").asString());
            send("GET", "/jobs/" + jobId, null, other, 404);
            JsonNode job = send("GET", "/jobs/" + jobId, null, teacher, 200);
            for (int attempt = 0; attempt < 40 && job.get("status").asString().equals("queued"); attempt++) {
                Thread.sleep(250);
                job = send("GET", "/jobs/" + jobId, null, teacher, 200);
            }
            assertThat(job.get("status").asString()).isEqualTo("finished");
            assertThat(job.get("result").get("sent").asInt()).isEqualTo(1);
            assertThat(job.get("result").get("total_recipients").asInt()).isEqualTo(1);
            assertThat(job.get("result").get("failed").asInt()).isZero();

            var sentMime = ArgumentCaptor.forClass(MimeMessage.class);
            verify(mail, timeout(5000)).send(sentMime.capture());
            MimeMessage delivered = sentMime.getValue();
            assertThat(delivered.getAllRecipients()[0].toString()).isEqualTo("daotao@example.test");
            assertThat(delivered.getSubject()).contains(subjectId);
            Multipart multipart = (Multipart) delivered.getContent();
            assertThat(multipart.getCount()).isEqualTo(2);
            var attachment = multipart.getBodyPart(1);
            assertThat(attachment.getFileName()).isEqualTo("bao-cao-" + subjectId + ".csv");
            String csvText = new String(attachment.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            assertThat(csvText).contains(studentId).contains("'=Nguy hiểm").contains("100");

            send("DELETE", base + "/" + primaryId, null, teacher, 204);
            send("DELETE", base + "/" + primaryId, null, teacher, 404);
            send("POST", base, Map.of("email_address", "daotao@example.test"), teacher, 201);
        } finally {
            if (jobId != null) db.sql("DELETE FROM report_email_job WHERE id = :id").param("id", jobId).update();
            db.sql("DELETE FROM email_recipient WHERE subject_id = :id").param("id", subjectId).update();
            db.sql("DELETE FROM checkin_history WHERE subject_id = :id").param("id", subjectId).update();
            db.sql("DELETE FROM enrollment WHERE subject_id = :id").param("id", subjectId).update();
            db.sql("DELETE FROM student WHERE student_id = :id").param("id", studentId).update();
            db.sql("DELETE FROM subject WHERE subject_id = :id").param("id", subjectId).update();
            send("POST", "/auth/logout", Map.of(), teacher, 200);
            send("POST", "/auth/logout", Map.of(), other, 200);
        }
    }
}
