package vn.iriaegis;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import jakarta.mail.Multipart;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@EnabledIfEnvironmentVariable(named = "IRIAEGIS_DEMO_PASSWORD", matches = ".+")
@ActiveProfiles("demo")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "iriaegis.auth.reset-from=reset@example.test")
class ServerContractTest {
    private final HttpClient http = HttpClient.newHttpClient();

    @LocalServerPort
    int port;

    @Autowired
    JsonMapper json;

    @Autowired
    JdbcClient db;

    @MockitoBean
    JavaMailSender mail;

    @Test
    void healthAndLoginErrorsFollowContract() throws Exception {
        assertThat(send("GET", "/health", null, null, 200).get("status").asString()).isEqualTo("healthy");
        assertThat(send("GET", "/subjects", null, null, 401).get("error").get("code").asString())
                .isEqualTo("INVALID_TOKEN");
        send("POST", "/auth/login", Map.of("username", "DEMO-01"), null, 422);
        send("POST", "/auth/login", Map.of("username", "DEMO-01", "password", "wrong"), null, 401);
    }

    @Test
    void tokenTypesScopeRefreshAndRevocation() throws Exception {
        String password = System.getenv("IRIAEGIS_DEMO_PASSWORD");
        JsonNode first = send("POST", "/auth/login", Map.of("email", "teacher.one@example.test", "password", password), null, 200);
        JsonNode second = send("POST", "/auth/login", Map.of("username", "DEMO-02", "password", password), null, 200);
        String access = first.get("access_token").asString();
        String refresh = first.get("refresh_token").asString();
        String other = second.get("access_token").asString();
        assertThat(first.get("admin").get("admin_id").asString()).isEqualTo("DEMO-01");
        assertThat(send("GET", "/auth/me", null, access, 200).get("admin").get("admin_id").asString()).isEqualTo("DEMO-01");

        assertSubject("/subjects?limit=5&offset=0&instructor_id=DEMO-02", access, "WEB301");
        assertSubject("/subjects?status=ASSIGNED&q=db201&sort=-updated_at", other, "DB201");
        assertThat(send("GET", "/subjects?offset=99", null, access, 200).get("total").asInt()).isPositive();
        send("GET", "/subjects?limit=501", null, access, 422);
        send("GET", "/subjects?sort=role", null, access, 422);

        send("GET", "/subjects", null, refresh, 401);
        send("POST", "/auth/refresh", Map.of("refresh_token", access), null, 401);
        String renewed = send("POST", "/auth/refresh", Map.of("refresh_token", refresh), null, 200)
                .get("access_token").asString();
        send("POST", "/auth/refresh", null, refresh, 200);
        send("POST", "/auth/logout", Map.of("refresh_token", second.get("refresh_token").asString()), access, 401);
        send("POST", "/auth/logout", Map.of("refresh_token", refresh), renewed, 200);
        send("POST", "/auth/refresh", Map.of("refresh_token", refresh), null, 401);
        send("GET", "/auth/me", null, access, 401);
        send("GET", "/auth/me", null, renewed, 401);
        send("GET", "/auth/me", null, other, 200);
        send("POST", "/auth/logout", Map.of(), other, 200);
    }

    private void assertSubject(String path, String access, String expected) throws Exception {
        JsonNode page = send("GET", path, null, access, 200);
        List<String> ids = page.get("items").valueStream().map(item -> item.get("subject_id").asString()).toList();
        assertThat(ids).containsExactly(expected);
        assertThat(page.get("total").asInt()).isEqualTo(1);
    }

    @Test
    void subjectChangesEnforceScopeAndSupportReassignment() throws Exception {
        String password = System.getenv("IRIAEGIS_DEMO_PASSWORD");
        String id = "IT-" + UUID.randomUUID();
        String root = temporaryAdmin("SUPER_ADMIN", 0);
        String first = login("DEMO-01", password);
        String second = login("DEMO-02", password);
        String superAdmin = login(root, password);
        String path = "/subjects/" + id;
        try {
            var body = Map.of("subject_id", id, "subject_name", "Integration course",
                    "instructor_id", "DEMO-02", "semester_start_date", "25/11/2026");
            JsonNode created = send("POST", "/subjects", body, first, 201);
            assertThat(created.get("instructor_id").asString()).isEqualTo("DEMO-01");
            send("POST", "/subjects", body, first, 409);
            send("GET", path, null, second, 403);
            send("PUT", path, Map.of("instructor_id", "DEMO-02"), first, 403);
            send("PUT", path, Map.of("semester_end_date", "2026-01-01"), first, 422);
            send("PUT", path, Map.of("semester_end_date", "30/02/2027"), first, 422);
            send("PUT", path, Map.of("instructor_id", "DEMO-02"), superAdmin, 200);
            send("GET", path, null, first, 403);
            assertThat(send("GET", path, null, second, 200).get("semester_start_date").asString()).isEqualTo("25/11/2026");
            send("DELETE", path, null, first, 403);
            send("DELETE", path, null, second, 204);
            send("GET", path, null, second, 404);
            assertThat(db.sql("SELECT deleted_at IS NOT NULL FROM subject WHERE subject_id = :id")
                    .param("id", id).query(Boolean.class).single()).isTrue();
        } finally {
            db.sql("DELETE FROM subject WHERE subject_id = :id").param("id", id).update();
            deleteTemporaryAdmin(root);
            send("POST", "/auth/logout", Map.of(), first, 200);
            send("POST", "/auth/logout", Map.of(), second, 200);
        }
    }

    @Test
    void passwordChangeClearsFirstLoginAndRevokesEverySession() throws Exception {
        String password = System.getenv("IRIAEGIS_DEMO_PASSWORD");
        String id = temporaryAdmin("ADMIN", 1);
        try {
            String access = login(id, password);
            String other = login(id, password);
            send("GET", "/subjects", null, access, 403);
            String next = UUID.randomUUID().toString();
            send("POST", "/auth/change-password", Map.of("current_password", "wrong", "new_password", next), access, 400);
            send("POST", "/auth/change-password", Map.of("current_password", password, "new_password", next), access, 200);
            send("GET", "/auth/me", null, access, 401);
            send("GET", "/auth/me", null, other, 401);
            send("POST", "/auth/login", Map.of("username", id, "password", password), null, 401);
            JsonNode actor = send("GET", "/auth/me", null, login(id, next), 200).get("admin");
            assertThat(actor.get("is_first_login").asInt()).isZero();
        } finally {
            deleteTemporaryAdmin(id);
        }
    }

    @Test
    void onlySuperAdminRegistersAndListsOtherAccounts() throws Exception {
        String password = System.getenv("IRIAEGIS_DEMO_PASSWORD");
        String root = temporaryAdmin("SUPER_ADMIN", 0);
        String id = "IT-" + UUID.randomUUID();
        try {
            String teacher = login("DEMO-01", password);
            String admin = login(root, password);
            var request = Map.of("admin_id", id, "email", id + "@example.test", "full_name", "New teacher",
                    "phone", "0901000000", "password", password);
            send("POST", "/auth/register", request, teacher, 403);
            JsonNode created = send("POST", "/auth/register", request, admin, 201);
            assertThat(created.get("is_first_login").asInt()).isEqualTo(1);
            assertThat(created.has("password_hash")).isFalse();
            send("POST", "/auth/register", request, admin, 409);
            send("GET", "/admins/" + id, null, teacher, 403);
            assertThat(send("GET", "/admins", null, teacher, 200).get("total").asInt()).isEqualTo(1);
            JsonNode list = send("GET", "/admins?q=" + id + "&role=ADMIN&sort=-updated_at", null, admin, 200);
            assertThat(list.get("items").get(0).get("phone").asString()).isEqualTo("0901000000");
            assertThat(list.get("items").get(0).get("updated_at").asString()).isNotBlank();
            send("GET", "/admins/" + id, null, admin, 200);
            send("POST", "/auth/logout", Map.of(), teacher, 200);
        } finally {
            deleteTemporaryAdmin(id);
            deleteTemporaryAdmin(root);
        }
    }

    @Test
    void recoveryEmailUsesExpiringSingleUseCodeAndRevokesSessions() throws Exception {
        String password = System.getenv("IRIAEGIS_DEMO_PASSWORD");
        String id = temporaryAdmin("ADMIN", 0);
        String email = id + "@example.test";
        try {
            String access = login(id, password);
            JsonNode unknown = send("POST", "/auth/forgot-password", Map.of("email", UUID.randomUUID() + "@example.test"), null, 200);
            JsonNode accepted = send("POST", "/auth/forgot-password", Map.of("email", email), null, 200);
            assertThat(accepted).isEqualTo(unknown);
            assertThat(accepted.get("expires_in").asInt()).isEqualTo(120);
            var messages = ArgumentCaptor.forClass(SimpleMailMessage.class);
            verify(mail, timeout(5000)).send(messages.capture());
            String first = messages.getValue().getText().lines().toList().getLast();
            db.sql("UPDATE password_reset_token SET expires_at = now(), issued_at = now() - interval '2 minutes' WHERE admin_id = :id")
                    .param("id", id).update();
            String next = UUID.randomUUID().toString();
            send("POST", "/auth/reset-password", Map.of("email", email, "reset_token", first, "new_password", next), null, 400);
            send("POST", "/auth/forgot-password", Map.of("email", email), null, 200);
            var nextMessages = ArgumentCaptor.forClass(SimpleMailMessage.class);
            verify(mail, timeout(5000).times(2)).send(nextMessages.capture());
            String second = nextMessages.getValue().getText().lines().toList().getLast();
            var reset = Map.of("email", email, "reset_token", second, "new_password", next);
            send("POST", "/auth/reset-password", reset, null, 200);
            send("POST", "/auth/reset-password", reset, null, 400);
            send("GET", "/auth/me", null, access, 401);
            send("GET", "/auth/me", null, login(id, next), 200);
        } finally {
            deleteTemporaryAdmin(id);
        }
    }

    private String login(String id, String password) throws Exception {
        return send("POST", "/auth/login", Map.of("username", id, "password", password), null, 200)
                .get("access_token").asString();
    }

    @Test
    void studentProfileAndPhotoFollowScopeAndSoftDeletion() throws Exception {
        String password = System.getenv("IRIAEGIS_DEMO_PASSWORD");
        String root = temporaryAdmin("SUPER_ADMIN", 0);
        String superAdmin = login(root, password);
        String teacher = login("DEMO-01", password);
        String other = login("DEMO-02", password);
        String id = "IT-" + UUID.randomUUID();
        String path = "/students/" + id;
        var image = new java.awt.image.BufferedImage(2, 2, java.awt.image.BufferedImage.TYPE_INT_RGB);
        var png = new java.io.ByteArrayOutputStream();
        javax.imageio.ImageIO.write(image, "png", png);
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
            assertThat(javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(stored.body())).getWidth()).isEqualTo(2);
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

    private HttpResponse<byte[]> download(String path, String token) throws Exception {
        return http.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/v1" + path))
                .header("Authorization", "Bearer " + token).GET().build(), HttpResponse.BodyHandlers.ofByteArray());
    }

    @Test
    void attendanceCoalescesConcurrentRetriesAndScopesHistory() throws Exception {
        String password = System.getenv("IRIAEGIS_DEMO_PASSWORD");
        String teacher = login("DEMO-01", password);
        String other = login("DEMO-02", password);
        String student = "IT-" + UUID.randomUUID();
        var body = new java.util.HashMap<String, String>(Map.of("student_id", student, "subject_id", "WEB301",
                "uuid", UUID.randomUUID().toString(), "checkin_date", "2026-11-20", "checkin_time", "07:30:00"));
        try {
            send("POST", "/students", Map.of("student_id", student, "full_name", "Attendance Test"), teacher, 201);
            send("POST", "/attendance", body, teacher, 422);
            send("POST", "/attendance", body, other, 403);
            send("POST", "/subjects/WEB301/students", Map.of("student_id", student), teacher, 201);
            var request = jsonRequest("POST", "/attendance", body, teacher);
            var first = http.sendAsync(request, HttpResponse.BodyHandlers.ofString());
            var second = http.sendAsync(request, HttpResponse.BodyHandlers.ofString());
            var responses = List.of(first.get(10, java.util.concurrent.TimeUnit.SECONDS),
                    second.get(10, java.util.concurrent.TimeUnit.SECONDS));
            assertThat(responses.stream().map(HttpResponse::statusCode)).containsExactlyInAnyOrder(201, 200);
            JsonNode receipt = json.readTree(responses.getFirst().body());
            long row = receipt.get("checkin_id").asLong();
            assertThat(json.readTree(responses.getLast().body()).get("checkin_id").asLong()).isEqualTo(row);
            assertThat(receipt.get("checkin_time").asString()).isEqualTo("07:30:00");

            var differentUuid = new java.util.HashMap<>(body);
            differentUuid.put("uuid", UUID.randomUUID().toString());
            send("POST", "/attendance", differentUuid, teacher, 409);
            var differentDate = new java.util.HashMap<>(body);
            differentDate.put("checkin_date", "2026-11-21");
            send("POST", "/attendance", differentDate, teacher, 409);
            assertThat(send("GET", "/attendance?subject_id=WEB301&date=2026-11-20", null, teacher, 200)
                    .get("total").asInt()).isEqualTo(1);
            assertThat(send("GET", "/checkins?student_id=" + student, null, other, 200).get("total").asInt()).isZero();
            var filtered = send("GET", "/checkins?student_id=" + student
                    + "&date_from=2026-11-20&date_to=2026-11-20", null, teacher, 200);
            assertThat(filtered.get("items").get(0).get("student_name").asString()).isEqualTo("Attendance Test");
            String summaryPath = "/subjects/WEB301/attendance-summary";
            send("GET", summaryPath, null, other, 403);
            JsonNode summary = send("GET", summaryPath + "?date_from=2026-11-20&date_to=2026-11-20", null, teacher, 200);
            assertThat(summary.get("total_sessions").asInt()).isEqualTo(1);
            JsonNode subtotal = summary.get("items").valueStream()
                    .filter(item -> item.get("student_id").asString().equals(student)).findFirst().orElseThrow();
            assertThat(subtotal.get("present_count").asInt()).isEqualTo(1);
            assertThat(subtotal.get("absent_count").asInt()).isZero();
            assertThat(subtotal.get("attendance_rate").asDouble()).isEqualTo(1);
            send("DELETE", "/checkins/" + row, null, other, 403);
            send("DELETE", "/checkins/" + row, null, teacher, 204);
            assertThat(send("GET", "/checkins?student_id=" + student, null, teacher, 200).get("total").asInt()).isZero();
            send("POST", "/attendance", body, teacher, 409);
            assertThat(send("POST", "/attendance", differentUuid, teacher, 201).get("checkin_id").asLong()).isNotEqualTo(row);
            send("DELETE", "/students/" + student, null, teacher, 200);
            JsonNode afterDelete = send("GET", summaryPath + "?date_from=2026-11-20&date_to=2026-11-20", null, teacher, 200);
            assertThat(afterDelete.get("total_sessions").asInt()).isZero();
        } finally {
            db.sql("DELETE FROM checkin_history WHERE student_id = :id").param("id", student).update();
            db.sql("DELETE FROM enrollment WHERE student_id = :id").param("id", student).update();
            db.sql("DELETE FROM student WHERE student_id = :id").param("id", student).update();
            send("POST", "/auth/logout", Map.of(), teacher, 200);
            send("POST", "/auth/logout", Map.of(), other, 200);
        }
    }

    @Test
    void csvJobImportsValidRowsAndReportsRejectedRowsToOwner() throws Exception {
        String password = System.getenv("IRIAEGIS_DEMO_PASSWORD");
        String teacher = login("DEMO-01", password);
        String other = login("DEMO-02", password);
        String id = "IT-" + UUID.randomUUID();
        UUID jobId = null;
        byte[] csv = ("\uFEFFstudent_id,full_name,checkin_password,class_name\r\n"
                + id + ",\"Học viên, thử nghiệm\",demo-only,QA\r\n"
                + id + ",Trùng,,\r\n"
                + "BAD!,Mã sai,,\r\n").getBytes(java.nio.charset.StandardCharsets.UTF_8);
        try {
            assertThat(upload("/import/csv?subject_id=WEB301", "text/csv", csv, other).statusCode()).isEqualTo(403);
            assertThat(upload("/import/csv?subject_id=WEB301", "text/csv",
                    "x,y\n1,2\n".getBytes(java.nio.charset.StandardCharsets.UTF_8), teacher).statusCode()).isEqualTo(422);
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

    private HttpResponse<String> upload(String path, String type, byte[] bytes, String token) throws Exception {
        String boundary = UUID.randomUUID().toString();
        var prefix = HttpRequest.BodyPublishers.ofString("--" + boundary
                + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"test\"\r\n"
                + "Content-Type: " + type + "\r\n\r\n");
        var suffix = HttpRequest.BodyPublishers.ofString("\r\n--" + boundary + "--\r\n");
        return http.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/v1" + path))
                .header("Authorization", "Bearer " + token)
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .POST(HttpRequest.BodyPublishers.concat(prefix, HttpRequest.BodyPublishers.ofByteArray(bytes), suffix))
                .build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void enrollmentScopesStudentRecordsAndRemovalPreservesOtherCourses() throws Exception {
        String password = System.getenv("IRIAEGIS_DEMO_PASSWORD");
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

    @Test
    void emailRecipientsFollowScopeAndReportJobSendsCsvAttachment() throws Exception {
        String password = System.getenv("IRIAEGIS_DEMO_PASSWORD");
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
            String csvText = new String(attachment.getInputStream().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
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

    private String temporaryAdmin(String role, int firstLogin) {
        UUID uuid = UUID.randomUUID();
        String id = "IT-" + uuid;
        db.sql("""
                INSERT INTO admin_account (admin_id, uuid, email, full_name, password_hash, role, is_first_login)
                SELECT :id, :uuid, :email, 'Integration Test', password_hash, :role, :first
                FROM admin_account WHERE admin_id = 'DEMO-01'
                """).param("id", id).param("uuid", uuid).param("email", id + "@example.test")
                .param("role", role).param("first", firstLogin).update();
        return id;
    }

    private void deleteTemporaryAdmin(String id) {
        db.sql("DELETE FROM admin_account WHERE admin_id = :id").param("id", id).update();
    }

    private HttpRequest jsonRequest(String method, String path, Object body, String token) {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/v1" + path));
        if (token != null) request.header("Authorization", "Bearer " + token);
        if (body != null) request.header("Content-Type", "application/json");
        var publisher = body == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body));
        return request.method(method, publisher).build();
    }

    private JsonNode send(String method, String path, Object body, String token, int status) throws Exception {
        var response = http.send(jsonRequest(method, path, body, token), HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).as("%s %s", method, path).isEqualTo(status);
        return response.body().isBlank() ? null : json.readTree(response.body());
    }
}
