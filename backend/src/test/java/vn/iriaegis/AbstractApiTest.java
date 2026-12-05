package vn.iriaegis;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import vn.iriaegis.biometrics.AiClient;

import static org.assertj.core.api.Assertions.assertThat;

@EnabledIfEnvironmentVariable(named = "IRIAEGIS_DEMO_PASSWORD", matches = ".+")
@ActiveProfiles("demo")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "iriaegis.auth.reset-from=reset@example.test")
abstract class AbstractApiTest {
    protected final HttpClient http = HttpClient.newHttpClient();

    @LocalServerPort
    protected int port;

    @Autowired
    protected JsonMapper json;

    @Autowired
    protected JdbcClient db;

    @MockitoBean
    protected JavaMailSender mail;

    @MockitoBean
    protected AiClient ai;

    protected String demoPassword() {
        return System.getenv("IRIAEGIS_DEMO_PASSWORD");
    }

    protected String login(String id, String password) throws Exception {
        return send("POST", "/auth/login", Map.of("username", id, "password", password), null, 200)
                .get("access_token").asString();
    }

    protected String temporaryAdmin(String role, int firstLogin) {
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

    protected void deleteTemporaryAdmin(String id) {
        db.sql("DELETE FROM admin_account WHERE admin_id = :id").param("id", id).update();
    }

    protected HttpRequest jsonRequest(String method, String path, Object body, String token) {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/v1" + path));
        if (token != null) request.header("Authorization", "Bearer " + token);
        if (body != null) request.header("Content-Type", "application/json");
        var publisher = body == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body));
        return request.method(method, publisher).build();
    }

    protected HttpResponse<String> sendRaw(String method, String path, Object body, String token, int status) throws Exception {
        var response = http.send(jsonRequest(method, path, body, token), HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).as("%s %s", method, path).isEqualTo(status);
        return response;
    }

    protected JsonNode send(String method, String path, Object body, String token, int status) throws Exception {
        var response = sendRaw(method, path, body, token, status);
        return response.body().isBlank() ? null : json.readTree(response.body());
    }

    protected HttpResponse<byte[]> download(String path, String token) throws Exception {
        return http.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/v1" + path))
                .header("Authorization", "Bearer " + token).GET().build(), HttpResponse.BodyHandlers.ofByteArray());
    }

    protected HttpResponse<String> upload(String path, String type, byte[] bytes, String token) throws Exception {
        return uploadWithFields(path, type, bytes, token, Map.of());
    }

    protected HttpResponse<String> uploadWithFields(String path, String type, byte[] bytes, String token,
                                                    Map<String, String> fields) throws Exception {
        String boundary = UUID.randomUUID().toString();
        var parts = new java.util.ArrayList<HttpRequest.BodyPublisher>();
        for (var entry : fields.entrySet()) {
            parts.add(HttpRequest.BodyPublishers.ofString("--" + boundary
                    + "\r\nContent-Disposition: form-data; name=\"" + entry.getKey() + "\"\r\n\r\n"
                    + entry.getValue() + "\r\n"));
        }
        parts.add(HttpRequest.BodyPublishers.ofString("--" + boundary
                + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"test\"\r\n"
                + "Content-Type: " + type + "\r\n\r\n"));
        parts.add(HttpRequest.BodyPublishers.ofByteArray(bytes));
        parts.add(HttpRequest.BodyPublishers.ofString("\r\n--" + boundary + "--\r\n"));
        return http.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/v1" + path))
                .header("Authorization", "Bearer " + token)
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .POST(HttpRequest.BodyPublishers.concat(parts.toArray(HttpRequest.BodyPublisher[]::new)))
                .build(), HttpResponse.BodyHandlers.ofString());
    }
}
