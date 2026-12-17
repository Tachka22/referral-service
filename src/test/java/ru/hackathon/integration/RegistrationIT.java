package ru.hackathon.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.javalin.Javalin;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.postgresql.ds.PGSimpleDataSource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import ru.hackathon.common.http.ErrorHandlers;
import ru.hackathon.controller.RegistrationController;
import ru.hackathon.repository.jdbc.JdbcUserRepository;
import ru.hackathon.service.ReferralCodeGenerator;
import ru.hackathon.service.RegistrationService;

import javax.sql.DataSource;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers
class RegistrationIT {
    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final HttpClient CLIENT = HttpClient.newHttpClient();

    private static DataSource dataSource;
    private static Javalin app;
    private static int port;

    @BeforeAll
    static void setUp() throws Exception {
        var postgres = new PGSimpleDataSource();
        postgres.setUrl(POSTGRES.getJdbcUrl());
        postgres.setUser(POSTGRES.getUsername());
        postgres.setPassword(POSTGRES.getPassword());
        dataSource = postgres;
        applySchema();

        var userRepository = new JdbcUserRepository(dataSource);
        var service = new RegistrationService(userRepository, new ReferralCodeGenerator());
        var controller = new RegistrationController(service);

        app = Javalin.create(config -> config.showJavalinBanner = false);
        ErrorHandlers.register(app);
        app.post("/api/register", controller::register);
        app.post("/api/register/join", controller::registerByInvite);
        app.start(0);
        port = app.port();
    }

    @AfterAll
    static void tearDown() {
        if (app != null) app.stop();
    }

    @BeforeEach
    void cleanDatabase() throws Exception {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "TRUNCATE TABLE friendships, friend_requests, users CASCADE")) {
            statement.executeUpdate();
        }
    }

    @Test
    void registersByLinkAndStoresReferralRelationInDatabase() throws Exception {
        var inviter = json(post("/api/register", "{\"login\":\"user1\"}"));
        var inviterId = inviter.get("id").asText();
        var inviterCode = inviter.get("referralCode").asText();
        assertTrue(inviterCode.matches("^[A-Z0-9]{8}$"));
        assertNull(rowInvitedBy(inviterId));

        var invitedResponse = post("/api/register/join?ref=" + inviterCode, "{\"login\":\"user2\"}");
        assertEquals(200, invitedResponse.statusCode());
        var invited = JSON.readTree(invitedResponse.body());
        assertEquals(inviterId, invited.get("invitedById").asText());
        assertEquals(inviterId, rowInvitedBy(invited.get("id").asText()));

        var manualResponse = post("/api/register/join",
                "{\"login\":\"user3\",\"referralCode\":\"" + invited.get("referralCode").asText() + "\"}");
        assertEquals(200, manualResponse.statusCode());
        var manual = JSON.readTree(manualResponse.body());
        assertEquals(invited.get("id").asText(), manual.get("invitedById").asText());
        assertEquals(3, userCount());
    }

    @Test
    void rollsBackRegistrationWhenReferralCodeIsUnknown() throws Exception {
        json(post("/api/register", "{\"login\":\"user1\"}"));

        var response = post("/api/register/join", "{\"login\":\"user2\",\"referralCode\":\"ZZZZ9999\"}");

        assertEquals(400, response.statusCode());
        assertEquals("UNKNOWN_REFERRAL_CODE", JSON.readTree(response.body()).get("code").asText());
        assertEquals(1, userCount());
        assertNull(findUserIdByLogin("user2"));
    }

    @Test
    void rejectsDuplicateLoginInRealDatabase() throws Exception {
        json(post("/api/register", "{\"login\":\"user1\"}"));

        var response = post("/api/register", "{\"login\":\"user1\"}");

        assertEquals(409, response.statusCode());
        assertEquals("LOGIN_ALREADY_EXISTS", JSON.readTree(response.body()).get("code").asText());
        assertEquals(1, userCount());
    }

    @Test
    void reusesExistingDemoCodeAndRejectsDuplicateRegistrationWithOwnCode() throws Exception {
        // A user can be registered by a seeded code, and a repeated registration with the same
        // login is rejected even if that login's own code is passed.
        var first = json(post("/api/register", "{\"login\":\"user1\"}"));
        var ownCode = first.get("referralCode").asText();

        var duplicate = post("/api/register/join?ref=" + ownCode, "{\"login\":\"user1\"}");

        assertEquals(409, duplicate.statusCode());
        assertEquals("LOGIN_ALREADY_EXISTS", JSON.readTree(duplicate.body()).get("code").asText());
        assertEquals(1, userCount());
    }

    private static void applySchema() throws Exception {
        var schema = Files.readString(Path.of("db", "migration", "V1__create_initial_schema.sql"));
        try (Connection connection = dataSource.getConnection();
             var statement = connection.createStatement()) {
            for (String sql : schema.split(";")) {
                if (!sql.isBlank()) {
                    statement.execute(sql);
                }
            }
        }
    }

    private static HttpResponse<String> post(String path, String body) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        return CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private static JsonNode json(HttpResponse<String> response) throws Exception {
        return JSON.readTree(response.body());
    }

    private static int userCount() throws Exception {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT count(*) FROM users");
             ResultSet result = statement.executeQuery()) {
            result.next();
            return result.getInt(1);
        }
    }

    private static String rowInvitedBy(String userId) throws Exception {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT invited_by_id FROM users WHERE id = ?::uuid")) {
            statement.setString(1, userId);
            try (ResultSet result = statement.executeQuery()) {
                assertTrue(result.next(), "User row must exist");
                return result.getString(1);
            }
        }
    }

    private static String findUserIdByLogin(String login) throws Exception {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT id FROM users WHERE login = ?")) {
            statement.setString(1, login);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? result.getString(1) : null;
            }
        }
    }
}
