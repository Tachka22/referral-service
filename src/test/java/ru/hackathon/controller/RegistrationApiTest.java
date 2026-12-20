package ru.hackathon.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.javalin.Javalin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.hackathon.common.http.ErrorHandlers;
import ru.hackathon.service.ReferralCodeGenerator;
import ru.hackathon.service.RegistrationService;
import ru.hackathon.support.InMemoryUserRepository;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegistrationApiTest {
    private final ObjectMapper json = new ObjectMapper();
    private final HttpClient client = HttpClient.newHttpClient();
    private InMemoryUserRepository users;
    private Javalin app;
    private int port;

    @BeforeEach
    void setUp() {
        users = new InMemoryUserRepository();
        var service = new RegistrationService(users, new ReferralCodeGenerator());
        var controller = new RegistrationController(service);
        app = Javalin.create(config -> config.showJavalinBanner = false);
        ErrorHandlers.register(app);
        app.post("/api/register", controller::register);
        app.post("/api/register/join", controller::registerByInvite);
        app.get("/internal-error", ctx -> {
            throw new IllegalStateException("Детали внутренней ошибки");
        });
        app.start(0);
        port = app.port();
    }

    @AfterEach
    void tearDown() {
        app.stop();
    }

    @Test
    void registersWithoutInvitation() throws Exception {
        var response = post("/api/register", "{\"login\":\"user1\"}");

        assertEquals(200, response.statusCode());
        var body = json.readTree(response.body());
        assertTrue(body.hasNonNull("id"));
        assertTrue(body.get("referralCode").asText().matches("^[A-Z0-9]{8}$"));
        assertTrue(body.has("invitedById"));
        assertTrue(body.get("invitedById").isNull());
        assertEquals(1, users.size());
    }

    @Test
    void registersByReferralCodeFromQuery() throws Exception {
        var inviter = register("user1");

        var response = post("/api/register/join?ref=" + inviter.get("referralCode").asText(),
                "{\"login\":\"user2\"}");

        assertEquals(200, response.statusCode());
        var body = json.readTree(response.body());
        assertEquals(inviter.get("id").asText(), body.get("invitedById").asText());
        assertFalse(body.get("referralCode").asText().equals(inviter.get("referralCode").asText()));
        assertEquals(2, users.size());
    }

    @Test
    void registersByReferralCodeFromJsonBody() throws Exception {
        var inviter = register("user1");

        var response = post("/api/register/join",
                "{\"login\":\"user2\",\"referralCode\":\"" + inviter.get("referralCode").asText() + "\"}");

        assertEquals(200, response.statusCode());
        var body = json.readTree(response.body());
        assertEquals(inviter.get("id").asText(), body.get("invitedById").asText());
        assertEquals(2, users.size());
    }

    @Test
    void rejectsUnknownReferralCode() throws Exception {
        register("user1");

        var response = post("/api/register/join", "{\"login\":\"user2\",\"referralCode\":\"ZZZZ9999\"}");

        assertEquals(400, response.statusCode());
        var body = json.readTree(response.body());
        assertEquals("UNKNOWN_REFERRAL_CODE", body.get("code").asText());
        assertFalse(body.get("message").asText().isBlank());
        assertEquals(1, users.size());
    }

    @Test
    void rejectsDuplicateLoginWithConflict() throws Exception {
        register("user1");

        var response = post("/api/register", "{\"login\":\"user1\"}");

        assertEquals(409, response.statusCode());
        var body = json.readTree(response.body());
        assertEquals("LOGIN_ALREADY_EXISTS", body.get("code").asText());
        assertEquals("Логин уже занят", body.get("message").asText());
        assertEquals(1, users.size());
    }

    @Test
    void rejectsMissingLoginAndReferralCode() throws Exception {
        var missingLogin = post("/api/register", "{}");
        assertEquals(400, missingLogin.statusCode());
        assertEquals("LOGIN_REQUIRED", json.readTree(missingLogin.body()).get("code").asText());

        var missingCode = post("/api/register/join", "{\"login\":\"user2\"}");
        assertEquals(400, missingCode.statusCode());
        assertEquals("REFERRAL_CODE_REQUIRED", json.readTree(missingCode.body()).get("code").asText());
    }

    @Test
    void rejectsMalformedJsonAndEmptyBody() throws Exception {
        var malformed = post("/api/register", "{not-json");
        assertEquals(400, malformed.statusCode());
        assertEquals("INVALID_REQUEST", json.readTree(malformed.body()).get("code").asText());

        var empty = post("/api/register", "");
        assertEquals(400, empty.statusCode());
        assertEquals("INVALID_REQUEST", json.readTree(empty.body()).get("code").asText());
    }

    @Test
    void get_internal_error_when_unexpected_exception_occurs_returns_json_server_error() throws Exception {
        // Arrange
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/internal-error"))
                .GET()
                .build();

        // Act
        var response = client.send(request, HttpResponse.BodyHandlers.ofString());

        // Assert
        assertEquals(500, response.statusCode());
        assertTrue(response.headers().firstValue("Content-Type").orElse("").startsWith("application/json"));
        var body = json.readTree(response.body());
        assertEquals("INTERNAL_SERVER_ERROR", body.get("code").asText());
        assertEquals("Внутренняя ошибка сервера", body.get("message").asText());
        assertFalse(response.body().contains("Детали внутренней ошибки"));
    }

    private JsonNode register(String login) throws Exception {
        var response = post("/api/register", "{\"login\":\"" + login + "\"}");
        assertEquals(200, response.statusCode());
        return json.readTree(response.body());
    }

    private HttpResponse<String> post(String path, String body) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
