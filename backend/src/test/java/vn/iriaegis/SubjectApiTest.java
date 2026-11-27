package vn.iriaegis;

import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

import static org.assertj.core.api.Assertions.assertThat;

class SubjectApiTest extends AbstractApiTest {
    @Test
    void subjectChangesEnforceScopeAndSupportReassignment() throws Exception {
        String password = demoPassword();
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
}
