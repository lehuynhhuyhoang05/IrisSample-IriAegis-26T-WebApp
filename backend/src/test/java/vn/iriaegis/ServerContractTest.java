package vn.iriaegis;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

@EnabledIfEnvironmentVariable(named = "IRIAEGIS_DEMO_PASSWORD", matches = ".+")
@ActiveProfiles("demo")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ServerContractTest {
    private final HttpClient http = HttpClient.newHttpClient();

    @LocalServerPort
    int port;

    @Autowired
    JsonMapper json;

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

    private JsonNode send(String method, String path, Object body, String token, int status) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/v1" + path));
        if (token != null) request.header("Authorization", "Bearer " + token);
        if (body != null) request.header("Content-Type", "application/json");
        var publisher = body == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body));
        var response = http.send(request.method(method, publisher).build(), HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).as("%s %s", method, path).isEqualTo(status);
        return response.body().isBlank() ? null : json.readTree(response.body());
    }
}
