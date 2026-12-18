package ru.hackathon.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.inject.AbstractModule;
import com.google.inject.Guice;
import com.google.inject.util.Modules;
import io.javalin.Javalin;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.postgresql.ds.PGSimpleDataSource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import ru.hackathon.common.http.ErrorHandlers;
import ru.hackathon.config.AppModule;
import ru.hackathon.config.Routes;

import javax.sql.DataSource;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers
class FriendAndReferralApiIT {
    private static final UUID U1 = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID U2 = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final UUID U3 = UUID.fromString("00000000-0000-0000-0000-000000000003");

    @Container
    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine");

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final HttpClient CLIENT = HttpClient.newHttpClient();

    private static DataSource dataSource;
    private static Javalin app;
    private static int port;

    @BeforeAll
    static void start_application() throws Exception {
        var source = new PGSimpleDataSource();
        source.setUrl(POSTGRES.getJdbcUrl());
        source.setUser(POSTGRES.getUsername());
        source.setPassword(POSTGRES.getPassword());
        dataSource = source;
        applySchema();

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
        port = app.port();
    }

    @AfterAll
    static void stop_application() {
        if (app != null) app.stop();
    }

    @BeforeEach
    void reset_data() throws Exception {
        execute("TRUNCATE TABLE friendships, friend_requests, users CASCADE");
        execute("INSERT INTO users (id, login, referral_code) VALUES (?, 'user1', 'DEMO0001')", U1);
        execute("INSERT INTO users (id, login, referral_code, invited_by_id) VALUES (?, 'user2', 'DEMO0002', ?)", U2, U1);
        execute("INSERT INTO users (id, login, referral_code, invited_by_id) VALUES (?, 'user3', 'DEMO0003', ?)", U3, U1);
    }

    @Test
    void get_friends_when_friendship_exists_returns_friends_for_both_users() throws Exception {
        // Arrange
        insertFriendship(U1, U2);

        // Act
        var firstUserFriends = get(U1, "/api/me/friends");
        var secondUserFriends = get(U2, "/api/me/friends");

        // Assert
        assertFriend(firstUserFriends, U2, "user2");
        assertFriend(secondUserFriends, U1, "user1");
    }

    @Test
    void delete_friend_when_friendship_exists_removes_friendship_for_both_users() throws Exception {
        // Arrange
        insertFriendship(U1, U2);

        // Act
        var response = delete(U1, "/api/me/friends/" + U2);
        var firstUserFriends = get(U1, "/api/me/friends");
        var secondUserFriends = get(U2, "/api/me/friends");

        // Assert
        assertEquals(204, response.statusCode());
        assertEquals(0, firstUserFriends.size());
        assertEquals(0, secondUserFriends.size());
        assertEquals(0, count("SELECT count(*) FROM friendships"));
    }

    @Test
    void delete_friend_when_repeated_keeps_friendship_absent() throws Exception {
        // Arrange
        insertFriendship(U1, U2);
        assertEquals(204, delete(U1, "/api/me/friends/" + U2).statusCode());

        // Act
        var repeatedResponse = delete(U1, "/api/me/friends/" + U2);

        // Assert
        assertEquals(204, repeatedResponse.statusCode());
        assertEquals(0, count("SELECT count(*) FROM friendships"));
    }

    @Test
    void delete_friend_when_users_have_referral_relation_preserves_referral_history() throws Exception {
        // Arrange
        insertFriendship(U1, U2);

        // Act
        var response = delete(U1, "/api/me/friends/" + U2);
        var referrals = get(U1, "/api/me/referrals");
        var inviter = get(U2, "/api/me/inviter");

        // Assert
        assertEquals(204, response.statusCode());
        assertEquals(U1.toString(), inviter.get("invitedById").asText());
        assertTrue(containsUser(referrals.get("items"), U2));
        assertEquals(1, count("SELECT count(*) FROM users WHERE id = ? AND invited_by_id = ?", U2, U1));
        assertEquals(0, count("SELECT count(*) FROM friendships"));
    }

    @Test
    void get_referral_code_when_user_exists_returns_owned_code() throws Exception {
        // Arrange
        var expectedCode = "DEMO0001";

        // Act
        var response = get(U1, "/api/me/referral-code");

        // Assert
        assertEquals(expectedCode, response.get("referralCode").asText());
    }

    @Test
    void get_inviter_when_user_was_invited_returns_inviter_id() throws Exception {
        // Arrange
        var expectedInviterId = U1;

        // Act
        var response = get(U2, "/api/me/inviter");

        // Assert
        assertEquals(expectedInviterId.toString(), response.get("invitedById").asText());
    }

    @Test
    void get_referrals_when_user_invited_multiple_users_returns_items_and_total() throws Exception {
        // Arrange
        var expectedReferralIds = java.util.Set.of(U2, U3);

        // Act
        var response = get(U1, "/api/me/referrals");

        // Assert
        assertEquals(2, response.get("total").asInt());
        assertEquals(2, response.get("items").size());
        var actualReferralIds = new java.util.HashSet<UUID>();
        response.get("items").forEach(item -> actualReferralIds.add(UUID.fromString(item.get("id").asText())));
        assertEquals(expectedReferralIds, actualReferralIds);
    }

    @Test
    void get_referrals_when_user_invited_nobody_returns_empty_list() throws Exception {
        // Arrange
        var userWithoutReferrals = U2;

        // Act
        var response = get(userWithoutReferrals, "/api/me/referrals");

        // Assert
        assertEquals(0, response.get("total").asInt());
        assertTrue(response.get("items").isArray());
        assertEquals(0, response.get("items").size());
    }

    @Test
    void get_protected_resources_when_user_header_missing_returns_unauthorized() throws Exception {
        // Arrange
        var referralRequest = request("/api/me/referral-code").GET().build();
        var friendsRequest = request("/api/me/friends").GET().build();

        // Act
        var referralResponse = CLIENT.send(referralRequest, HttpResponse.BodyHandlers.ofString());
        var friendsResponse = CLIENT.send(friendsRequest, HttpResponse.BodyHandlers.ofString());

        // Assert
        assertUnauthorized(referralResponse);
        assertUnauthorized(friendsResponse);
    }

    private static void applySchema() throws Exception {
        var schema = Files.readString(Path.of("db", "migration", "V1__create_initial_schema.sql"));
        try (Connection connection = dataSource.getConnection(); var statement = connection.createStatement()) {
            statement.execute(schema);
        }
    }

    private static JsonNode get(UUID userId, String path) throws Exception {
        var response = CLIENT.send(request(path)
                        .header("X-User-Id", userId.toString())
                        .GET()
                        .build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode(), response.body());
        return JSON.readTree(response.body());
    }

    private static HttpResponse<String> delete(UUID userId, String path) throws Exception {
        return CLIENT.send(request(path)
                        .header("X-User-Id", userId.toString())
                        .DELETE()
                        .build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private static HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path));
    }

    private static void insertFriendship(UUID firstUserId, UUID secondUserId) throws Exception {
        var first = firstUserId.compareTo(secondUserId) < 0 ? firstUserId : secondUserId;
        var second = firstUserId.compareTo(secondUserId) < 0 ? secondUserId : firstUserId;
        execute("INSERT INTO friendships (first_user_id, second_user_id) VALUES (?, ?)", first, second);
    }

    private static void execute(String sql, Object... parameters) throws Exception {
        try (var connection = dataSource.getConnection(); var statement = connection.prepareStatement(sql)) {
            for (int index = 0; index < parameters.length; index++) {
                statement.setObject(index + 1, parameters[index]);
            }
            statement.executeUpdate();
        }
    }

    private static int count(String sql, Object... parameters) throws Exception {
        try (var connection = dataSource.getConnection(); var statement = connection.prepareStatement(sql)) {
            for (int index = 0; index < parameters.length; index++) {
                statement.setObject(index + 1, parameters[index]);
            }
            try (var result = statement.executeQuery()) {
                assertTrue(result.next());
                return result.getInt(1);
            }
        }
    }

    private static void assertFriend(JsonNode friends, UUID expectedId, String expectedLogin) {
        assertTrue(friends.isArray());
        assertEquals(1, friends.size());
        assertEquals(expectedId.toString(), friends.get(0).get("userId").asText());
        assertEquals(expectedLogin, friends.get(0).get("login").asText());
    }

    private static boolean containsUser(JsonNode users, UUID userId) {
        for (var user : users) {
            if (userId.toString().equals(user.get("id").asText())) return true;
        }
        return false;
    }

    private static void assertUnauthorized(HttpResponse<String> response) throws Exception {
        assertEquals(401, response.statusCode());
        var body = JSON.readTree(response.body());
        assertEquals("UNAUTHORIZED", body.get("code").asText());
    }
}
