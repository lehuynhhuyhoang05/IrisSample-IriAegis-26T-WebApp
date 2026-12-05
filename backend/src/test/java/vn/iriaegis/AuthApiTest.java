package vn.iriaegis;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.SimpleMailMessage;
import tools.jackson.databind.JsonNode;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

class AuthApiTest extends AbstractApiTest {
    @Test
    void healthIncludesRequestIdAndLoginErrorsFollowContract() throws Exception {
        var health = sendRaw("GET", "/health", null, null, 200);
        assertThat(health.headers().firstValue("X-Request-Id")).isPresent();
        assertThat(json.readTree(health.body()).get("status").asString()).isEqualTo("healthy");
        assertThat(send("GET", "/subjects", null, null, 401).get("error").get("code").asString())
                .isEqualTo("INVALID_TOKEN");
        send("POST", "/auth/login", Map.of("username", "DEMO-01"), null, 422);
        send("POST", "/auth/login", Map.of("username", "DEMO-01", "password", "wrong"), null, 401);
    }

    @Test
    void tokenTypesScopeRefreshAndRevocation() throws Exception {
        String password = demoPassword();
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

    @Test
    void passwordChangeClearsFirstLoginAndRevokesEverySession() throws Exception {
        String password = demoPassword();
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
        String password = demoPassword();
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
        String password = demoPassword();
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

    private void assertSubject(String path, String access, String expected) throws Exception {
        JsonNode page = send("GET", path, null, access, 200);
        List<String> ids = page.get("items").valueStream().map(item -> item.get("subject_id").asString()).toList();
        assertThat(ids).containsExactly(expected);
        assertThat(page.get("total").asInt()).isEqualTo(1);
    }
}
