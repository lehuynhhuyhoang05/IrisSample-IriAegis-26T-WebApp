package vn.iriaegis;

import java.net.http.HttpResponse;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

import static org.assertj.core.api.Assertions.assertThat;

class AttendanceApiTest extends AbstractApiTest {
    @Test
    void attendanceCoalescesConcurrentRetriesAndScopesHistory() throws Exception {
        String password = demoPassword();
        String teacher = login("DEMO-01", password);
        String other = login("DEMO-02", password);
        String student = "IT-" + UUID.randomUUID();
        var body = new HashMap<>(Map.of("student_id", student, "subject_id", "WEB301",
                "uuid", UUID.randomUUID().toString(), "checkin_date", "2026-11-20", "checkin_time", "07:30:00"));
        try {
            send("POST", "/students", Map.of("student_id", student, "full_name", "Attendance Test"), teacher, 201);
            send("POST", "/attendance", body, teacher, 422);
            send("POST", "/attendance", body, other, 403);
            send("POST", "/subjects/WEB301/students", Map.of("student_id", student), teacher, 201);
            var request = jsonRequest("POST", "/attendance", body, teacher);
            var first = http.sendAsync(request, HttpResponse.BodyHandlers.ofString());
            var second = http.sendAsync(request, HttpResponse.BodyHandlers.ofString());
            var responses = List.of(first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS));
            assertThat(responses.stream().map(HttpResponse::statusCode)).containsExactlyInAnyOrder(201, 200);
            JsonNode receipt = json.readTree(responses.getFirst().body());
            long row = receipt.get("checkin_id").asLong();
            assertThat(json.readTree(responses.getLast().body()).get("checkin_id").asLong()).isEqualTo(row);
            assertThat(receipt.get("checkin_time").asString()).isEqualTo("07:30:00");

            var differentUuid = new HashMap<>(body);
            differentUuid.put("uuid", UUID.randomUUID().toString());
            send("POST", "/attendance", differentUuid, teacher, 409);
            var differentDate = new HashMap<>(body);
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
}
