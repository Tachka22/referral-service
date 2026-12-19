package ru.hackathon.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.inject.AbstractModule;
import com.google.inject.Guice;
import com.google.inject.util.Modules;
import io.javalin.Javalin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.postgresql.ds.PGSimpleDataSource;
import org.testcontainers.postgresql.PostgreSQLContainer;
import ru.hackathon.common.http.ErrorHandlers;
import ru.hackathon.config.AppModule;
import ru.hackathon.config.Routes;
import ru.hackathon.model.RequestStatus;

import javax.sql.DataSource;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.HashSet;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FriendRequestApiTest {
    static final UUID U1 = UUID.fromString("00000000-0000-0000-0000-000000000001");
    static final UUID U2 = UUID.fromString("00000000-0000-0000-0000-000000000002");
    static final UUID U3 = UUID.fromString("00000000-0000-0000-0000-000000000003");
    static final String INCOMING = "/api/me/friend-requests/incoming";
    static final String OUTGOING = "/api/me/friend-requests/outgoing";
    static final ObjectMapper JSON = new ObjectMapper();
    private static final HttpClient CLIENT = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    private TestApplication application;

    @BeforeEach
    void setUp() throws Exception {
        application = new TestApplication();
    }

    @AfterEach
    void tearDown() {
        if (application != null) application.close();
    }

    @Test
    void persistsPendingRequestAndReturnsSameIdOnRepeatWithoutCreatingFriendship() throws Exception {
        var first = application.send(U1, U2);
        assertEquals(200, first.statusCode());
        var body = JSON.readTree(first.body());
        assertEquals("pending", body.get("status").asText());
        var requestId = UUID.fromString(body.get("id").asText());
        assertEquals(200, application.send(U1, U2).statusCode());
        assertEquals(body, JSON.readTree(application.send(U1, U2).body()));
        assertError(application.send(U2, U1), 409, "INCOMING_REQUEST_EXISTS");

        try (var connection = application.dataSource.getConnection();
             var statement = connection.prepareStatement("SELECT sender_id, recipient_id, status FROM friend_requests WHERE id = ?")) {
            statement.setObject(1, requestId);
            try (var result = statement.executeQuery()) {
                assertTrue(result.next());
                assertEquals(U1, result.getObject("sender_id", UUID.class));
                assertEquals(U2, result.getObject("recipient_id", UUID.class));
                assertEquals("pending", result.getString("status"));
                assertFalse(result.next());
            }
        }
        assertEquals(1, application.count("SELECT count(*) FROM friend_requests"));
        assertEquals(0, application.count("SELECT count(*) FROM friendships"));
        assertEquals(3, application.count("SELECT count(*) FROM users"));
        assertEquals(1, application.count("SELECT count(*) FROM users WHERE login = 'user2' AND invited_by_id = ?", U1));
    }

    @Test
    void readsOnlyOwnIncomingPendingAndAllOwnOutgoingStatuses() throws Exception {
        var pendingId = application.insertRequest(U1, U2, RequestStatus.PENDING);
        for (var status : new RequestStatus[]{RequestStatus.ACCEPTED, RequestStatus.REJECTED, RequestStatus.CANCELLED}) {
            application.insertRequest(U1, U2, status);
        }
        application.insertRequest(U3, U1, RequestStatus.PENDING);

        var incoming = application.get(U2, INCOMING);
        assertEquals(1, incoming.size());
        assertEquals(pendingId.toString(), incoming.get(0).get("id").asText());
        assertEquals(U1.toString(), incoming.get(0).get("senderId").asText());
        assertEquals("pending", incoming.get(0).get("status").asText());
        assertTrue(application.get(U3, INCOMING).isEmpty());
        assertTrue(application.get(U2, OUTGOING).isEmpty());

        var outgoing = application.get(U1, OUTGOING);
        assertEquals(4, outgoing.size());
        var statuses = new HashSet<String>();
        for (var request : outgoing) {
            assertEquals(U2.toString(), request.get("recipientId").asText());
            statuses.add(request.get("status").asText());
        }
        assertEquals(java.util.Set.of("pending", "accepted", "rejected", "cancelled"), statuses);
        assertEquals(outgoing, application.get(U1, OUTGOING));
    }

    @Test
    void acceptsRequestInOneTransactionAndDoesNotRestoreDeletedFriendship() throws Exception {
        var sent = JSON.readTree(application.send(U1, U2).body());
        var requestId = UUID.fromString(sent.get("id").asText());

        var accepted = application.action(U2, requestId, "accept");
        assertEquals(200, accepted.statusCode());
        assertEquals("accepted", JSON.readTree(accepted.body()).get("status").asText());
        assertEquals(1, application.count("SELECT count(*) FROM friendships"));
        assertEquals(1, application.count("SELECT count(*) FROM friendships WHERE first_user_id = ? AND second_user_id = ?", U1, U2));
        assertEquals("accepted", application.requestStatus(requestId));

        var repeated = application.action(U2, requestId, "accept");
        assertEquals(200, repeated.statusCode());
        assertEquals("accepted", JSON.readTree(repeated.body()).get("status").asText());

        application.execute("DELETE FROM friendships WHERE first_user_id = ? AND second_user_id = ?", U1, U2);
        var afterDeletion = application.action(U2, requestId, "accept");
        assertEquals(200, afterDeletion.statusCode());
        assertEquals(0, application.count("SELECT count(*) FROM friendships"));
    }

    @Test
    void acceptsAndRemovesFriendshipWhenUuidsHaveDifferentSignBits() throws Exception {
        var sender = UUID.fromString("80000000-0000-4000-8000-000000000004");
        application.execute("INSERT INTO users (id, login, referral_code) VALUES (?, 'user4', 'DEMO0004')", sender);

        var sent = application.send(sender, U1);
        assertEquals(200, sent.statusCode(), sent.body());
        var requestId = UUID.fromString(JSON.readTree(sent.body()).get("id").asText());
        var accepted = application.action(U1, requestId, "accept");
        assertEquals(200, accepted.statusCode(), accepted.body());
        assertEquals("accepted", application.requestStatus(requestId));
        assertEquals(1, application.count(
                "SELECT count(*) FROM friendships WHERE first_user_id = ? AND second_user_id = ?", U1, sender));
        assertError(application.send(U1, sender), 409, "ALREADY_FRIENDS");
        assertError(application.send(sender, U1), 409, "ALREADY_FRIENDS");

        var deleted = application.deleteFriend(sender, U1);
        assertEquals(204, deleted.statusCode(), deleted.body());
        assertTrue(application.get(sender, "/api/me/friends").isEmpty());
        assertTrue(application.get(U1, "/api/me/friends").isEmpty());
    }

    @Test
    void rejectsRequestIdempotentlyAndDoesNotAllowChangingDecision() throws Exception {
        var requestId = UUID.fromString(JSON.readTree(application.send(U1, U2).body()).get("id").asText());

        var rejected = application.action(U2, requestId, "reject");
        assertEquals(200, rejected.statusCode());
        assertEquals("rejected", JSON.readTree(rejected.body()).get("status").asText());
        assertEquals(200, application.action(U2, requestId, "reject").statusCode());
        assertError(application.action(U2, requestId, "accept"), 409, "REQUEST_ALREADY_DECIDED");
        assertEquals(0, application.count("SELECT count(*) FROM friendships"));
        assertEquals("rejected", application.requestStatus(requestId));
    }

    @Test
    void cancelsRequestOnlyForSenderAndIsIdempotent() throws Exception {
        var requestId = UUID.fromString(JSON.readTree(application.send(U1, U2).body()).get("id").asText());

        assertError(application.action(U2, requestId, "cancel"), 403, "FORBIDDEN");
        var cancelled = application.action(U1, requestId, "cancel");
        assertEquals(200, cancelled.statusCode());
        assertEquals("cancelled", JSON.readTree(cancelled.body()).get("status").asText());
        assertEquals(200, application.action(U1, requestId, "cancel").statusCode());
        assertError(application.action(U2, requestId, "accept"), 409, "REQUEST_ALREADY_DECIDED");
        assertEquals("cancelled", application.requestStatus(requestId));
    }

    @Test
    void acceptsOrRejectsOnlyForRecipient() throws Exception {
        var requestId = UUID.fromString(JSON.readTree(application.send(U1, U2).body()).get("id").asText());

        assertError(application.action(U1, requestId, "accept"), 403, "FORBIDDEN");
        assertError(application.action(U3, requestId, "reject"), 403, "FORBIDDEN");
        assertEquals("pending", application.requestStatus(requestId));
    }

    static final class TestApplication implements AutoCloseable {
        private final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16-alpine");
        private DataSource dataSource;
        private Javalin app;

        TestApplication() throws Exception {
            try {
                postgres.start();
                dataSource = newDataSource();
                var schema = Files.readString(Path.of("db", "migration", "V1__create_initial_schema.sql"));
                try (var connection = dataSource.getConnection(); var statement = connection.createStatement()) {
                    statement.execute(schema);
                }
                execute("INSERT INTO users (id, login, referral_code) VALUES (?, 'user1', 'DEMO0001')", U1);
                execute("INSERT INTO users (id, login, referral_code, invited_by_id) VALUES (?, 'user2', 'DEMO0002', ?)", U2, U1);
                execute("INSERT INTO users (id, login, referral_code) VALUES (?, 'user3', 'DEMO0003')", U3);
                startApp();
            } catch (Exception exception) {
                close();
                throw exception;
            }
        }

        void restart() {
            app.stop();
            dataSource = newDataSource();
            startApp();
        }

        @Override
        public void close() {
            try {
                if (app != null) app.stop();
            } finally {
                postgres.close();
            }
        }

        private void startApp() {
            var injector = Guice.createInjector(Modules.override(new AppModule()).with(new AbstractModule() {
                @Override
                protected void configure() {
                    bind(DataSource.class).toInstance(dataSource);
                }
            }));
            app = Javalin.create(config -> config.showJavalinBanner = false);
            ErrorHandlers.register(app);
            injector.getInstance(Routes.class).register(app);
            app.start("127.0.0.1", 0);
        }

        private DataSource newDataSource() {
            var source = new PGSimpleDataSource();
            source.setUrl(postgres.getJdbcUrl());
            source.setUser(postgres.getUsername());
            source.setPassword(postgres.getPassword());
            return source;
        }

        HttpResponse<String> send(UUID sender, UUID recipient) throws Exception {
            var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + app.port() + "/api/friend-requests"))
                    .timeout(Duration.ofSeconds(15))
                    .header("Content-Type", "application/json")
                    .header("X-User-Id", sender.toString())
                    .POST(HttpRequest.BodyPublishers.ofString("{\"recipientId\":\"" + recipient + "\"}"))
                    .build();
            return CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
        }

        HttpResponse<String> action(UUID userId, UUID requestId, String action) throws Exception {
            var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + app.port()
                            + "/api/friend-requests/" + requestId + "/" + action))
                    .timeout(Duration.ofSeconds(15))
                    .header("X-User-Id", userId.toString())
                    .POST(HttpRequest.BodyPublishers.noBody())
                    .build();
            return CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
        }

        HttpResponse<String> deleteFriend(UUID userId, UUID friendId) throws Exception {
            var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + app.port()
                            + "/api/me/friends/" + friendId))
                    .timeout(Duration.ofSeconds(15))
                    .header("X-User-Id", userId.toString())
                    .DELETE()
                    .build();
            return CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
        }

        JsonNode get(UUID user, String path) throws Exception {
            var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + app.port() + path))
                    .timeout(Duration.ofSeconds(15)).header("X-User-Id", user.toString()).GET().build();
            var response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
            assertEquals(200, response.statusCode(), response.body());
            return JSON.readTree(response.body());
        }

        UUID insertRequest(UUID sender, UUID recipient, RequestStatus status) throws Exception {
            var id = UUID.randomUUID();
            execute("INSERT INTO friend_requests (id, sender_id, recipient_id, status) VALUES (?, ?, ?, ?)",
                    id, sender, recipient, status.value());
            return id;
        }

        String requestStatus(UUID requestId) throws Exception {
            try (var connection = dataSource.getConnection();
                 var statement = connection.prepareStatement("SELECT status FROM friend_requests WHERE id = ?")) {
                statement.setObject(1, requestId);
                try (var result = statement.executeQuery()) {
                    assertTrue(result.next());
                    return result.getString("status");
                }
            }
        }

        void execute(String sql, Object... parameters) throws Exception {
            try (var connection = dataSource.getConnection(); var statement = connection.prepareStatement(sql)) {
                for (int i = 0; i < parameters.length; i++) statement.setObject(i + 1, parameters[i]);
                statement.executeUpdate();
            }
        }

        int count(String sql, Object... parameters) throws Exception {
            try (var connection = dataSource.getConnection(); var statement = connection.prepareStatement(sql)) {
                for (int i = 0; i < parameters.length; i++) statement.setObject(i + 1, parameters[i]);
                try (var result = statement.executeQuery()) {
                    assertTrue(result.next());
                    return result.getInt(1);
                }
            }
        }
    }

    private static void assertError(HttpResponse<String> response, int status, String code) throws Exception {
        assertEquals(status, response.statusCode(), response.body());
        var body = JSON.readTree(response.body());
        assertEquals(code, body.get("code").asText());
        assertFalse(body.get("message").asText().isBlank());
    }
}
