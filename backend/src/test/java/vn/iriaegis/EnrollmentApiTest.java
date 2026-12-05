package vn.iriaegis;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

import static org.assertj.core.api.Assertions.assertThat;

class EnrollmentApiTest extends AbstractApiTest {
    @Test
    void studentProfileAndPhotoFollowScopeAndSoftDeletion() throws Exception {
        String password = demoPassword();
        String root = temporaryAdmin("SUPER_ADMIN", 0);
        String superAdmin = login(root, password);
        String teacher = login("DEMO-01", password);
        String other = login("DEMO-02", password);
        String id = "IT-" + UUID.randomUUID();
        String path = "/students/" + id;
        var image = new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB);
        var png = new ByteArrayOutputStream();
        ImageIO.write(image, "png", png);
        try {
            send("POST", "/students", Map.of("student_id", id, "full_name", "Before edit", "subject_id", "WEB301"), teacher, 201);
            send("PUT", path, Map.of("full_name", "Wrong account"), other, 403);
            send("PUT", path, Map.of("photo_path", "D:/untrusted/photo.png"), teacher, 422);
            assertThat(send("PUT", path, Map.of("full_name", "After edit"), teacher, 200)
                    .get("seq").asLong()).isEqualTo(1);
            send("GET", path + "/photo", null, teacher, 404);
            assertThat(upload(path + "/photo", "image/png", new byte[]{1, 2, 3}, teacher).statusCode()).isEqualTo(422);
            assertThat(upload(path + "/photo", "image/jpeg", png.toByteArray(), teacher).statusCode()).isEqualTo(422);
            assertThat(upload(path + "/photo", "image/png", png.toByteArray(), teacher).statusCode()).isEqualTo(200);
            assertThat(send("GET", path, null, teacher, 200).get("photo_path").asString()).isEqualTo(path + "/photo");
            assertThat(download(path + "/photo", other).statusCode()).isEqualTo(403);
            var stored = download(path + "/photo", teacher);
            assertThat(stored.statusCode()).isEqualTo(200);
            assertThat(stored.headers().firstValue("Content-Type")).contains("image/png");
            assertThat(stored.headers().firstValue("Cache-Control").orElse("")).contains("no-store");
            assertThat(ImageIO.read(new ByteArrayInputStream(stored.body())).getWidth()).isEqualTo(2);
            send("POST", "/subjects/DB201/students", Map.of("student_id", id), other, 201);
            send("PUT", path, Map.of("full_name", "Shared"), teacher, 403);
            assertThat(upload(path + "/photo", "image/png", png.toByteArray(), teacher).statusCode()).isEqualTo(403);
            send("DELETE", path, null, teacher, 403);
            send("DELETE", path, null, superAdmin, 200);
            send("GET", path, null, superAdmin, 404);
            send("GET", path + "/photo", null, superAdmin, 404);
            assertThat(db.sql("SELECT seq FROM student WHERE student_id = :id AND deleted_at IS NOT NULL")
                    .param("id", id).query(Long.class).single()).isEqualTo(3);
        } finally {
            db.sql("DELETE FROM enrollment WHERE student_id = :id").param("id", id).update();
            db.sql("DELETE FROM student WHERE student_id = :id").param("id", id).update();
            deleteTemporaryAdmin(root);
            send("POST", "/auth/logout", Map.of(), teacher, 200);
            send("POST", "/auth/logout", Map.of(), other, 200);
        }
    }

    @Test
    void csvJobImportsValidRowsAndReportsRejectedRowsToOwner() throws Exception {
        String password = demoPassword();
        String teacher = login("DEMO-01", password);
        String other = login("DEMO-02", password);
        String id = "IT-" + UUID.randomUUID();
        UUID jobId = null;
        byte[] csv = ("\uFEFFstudent_id,full_name,checkin_password,class_name\r\n"
                + id + ",\"Học viên, thử nghiệm\",demo-only,QA\r\n"
                + id + ",Trùng,,\r\n"
                + "BAD!,Mã sai,,\r\n").getBytes(StandardCharsets.UTF_8);
        try {
            assertThat(upload("/import/csv?subject_id=WEB301", "text/csv", csv, other).statusCode()).isEqualTo(403);
            assertThat(upload("/import/csv?subject_id=WEB301", "text/csv",
                    "x,y\n1,2\n".getBytes(StandardCharsets.UTF_8), teacher).statusCode()).isEqualTo(422);
            var accepted = upload("/import/csv?subject_id=WEB301", "text/csv", csv, teacher);
            assertThat(accepted.statusCode()).isEqualTo(202);
            jobId = UUID.fromString(json.readTree(accepted.body()).get("job_id").asString());
            String path = "/jobs/" + jobId;
            send("GET", path, null, other, 404);
            JsonNode job = send("GET", path, null, teacher, 200);
            for (int attempt = 0; attempt < 40 && job.get("status").asString().equals("queued"); attempt++) {
                Thread.sleep(250);
                job = send("GET", path, null, teacher, 200);
            }
            assertThat(job.get("status").asString()).isEqualTo("finished");
            assertThat(job.get("result").get("imported").asInt()).isEqualTo(1);
            assertThat(job.get("result").get("skipped").asInt()).isEqualTo(2);
            assertThat(job.get("result").get("errors").size()).isEqualTo(2);
            assertThat(db.sql("SELECT payload IS NULL FROM student_csv_job WHERE id = :id")
                    .param("id", jobId).query(Boolean.class).single()).isTrue();
            JsonNode student = send("GET", "/students/" + id, null, teacher, 200);
            assertThat(student.get("full_name").asString()).isEqualTo("Học viên, thử nghiệm");
            assertThat(student.get("class_name").asString()).isEqualTo("QA");
        } finally {
            if (jobId != null) db.sql("DELETE FROM student_csv_job WHERE id = :id").param("id", jobId).update();
            db.sql("DELETE FROM enrollment WHERE student_id = :id").param("id", id).update();
            db.sql("DELETE FROM student WHERE student_id = :id").param("id", id).update();
            send("POST", "/auth/logout", Map.of(), teacher, 200);
            send("POST", "/auth/logout", Map.of(), other, 200);
        }
    }

    @Test
    void enrollmentScopesStudentRecordsAndRemovalPreservesOtherCourses() throws Exception {
        String password = demoPassword();
        String first = login("DEMO-01", password);
        String second = login("DEMO-02", password);
        String id = "IT-" + UUID.randomUUID();
        var student = Map.of("student_id", id, "full_name", "Integration Student", "subject_id", "WEB301",
                "checkin_password", "test-only");
        String firstRoster = "/subjects/WEB301/students";
        String secondRoster = "/subjects/DB201/students";
        try {
            send("POST", "/students", student, second, 403);
            JsonNode created = send("POST", "/students", student, first, 201);
            assertThat(created.has("checkin_password_hash")).isFalse();
            send("POST", "/students", student, first, 409);
            send("GET", "/students/" + id, null, second, 403);
            send("GET", firstRoster, null, second, 403);
            JsonNode roster = send("GET", firstRoster + "?q=" + id, null, first, 200);
            assertThat(roster.get("items").get(0).get("enrollment_status").asString()).isEqualTo("Enrolled");
            assertThat(send("GET", "/students?q=" + id, null, second, 200).get("total").asInt()).isZero();

            send("POST", secondRoster, Map.of("student_id", id), second, 201);
            send("POST", secondRoster, Map.of("student_id", id), second, 409);
            send("DELETE", firstRoster + "/" + id, null, first, 204);
            send("GET", "/students/" + id, null, first, 403);
            assertThat(send("GET", "/students/" + id, null, second, 200).get("student_id").asString()).isEqualTo(id);
        } finally {
            db.sql("DELETE FROM enrollment WHERE student_id = :id").param("id", id).update();
            db.sql("DELETE FROM student WHERE student_id = :id").param("id", id).update();
            send("POST", "/auth/logout", Map.of(), first, 200);
            send("POST", "/auth/logout", Map.of(), second, 200);
        }
    }
}
