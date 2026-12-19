package ru.hackathon.repository.jdbc;

import com.google.inject.Inject;
import ru.hackathon.model.User;
import ru.hackathon.repository.FriendshipRepository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class JdbcFriendshipRepository implements FriendshipRepository {

    private static final String SELECT_FRIENDS_SQL = """
            SELECT u.id, u.login, u.referral_code, u.invited_by_id
            FROM friendships f
            JOIN users u
              ON u.id = CASE
                            WHEN f.first_user_id = ? THEN f.second_user_id
                            ELSE f.first_user_id
                        END
            WHERE f.first_user_id = ? OR f.second_user_id = ?
            ORDER BY u.login
            """;

    // PostgreSQL сравнивает UUID иначе, чем UUID.compareTo. Порядок пары задаёт сама БД.
    private static final String INSERT_FRIENDSHIP_SQL = """
            INSERT INTO friendships (first_user_id, second_user_id)
            VALUES (LEAST(?, ?), GREATEST(?, ?))
            ON CONFLICT DO NOTHING
            """;

    private static final String FRIENDSHIP_CONDITION = """
            WHERE first_user_id = LEAST(?, ?) AND second_user_id = GREATEST(?, ?)
            """;
    private static final String DELETE_FRIENDSHIP_SQL = "DELETE FROM friendships " + FRIENDSHIP_CONDITION;
    private static final String EXISTS_FRIENDSHIP_SQL = "SELECT 1 FROM friendships " + FRIENDSHIP_CONDITION;

    private final DataSource dataSource;

    @Inject
    public JdbcFriendshipRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public List<User> findFriends(UUID userId) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_FRIENDS_SQL)) {
            statement.setObject(1, userId);
            statement.setObject(2, userId);
            statement.setObject(3, userId);
            try (ResultSet result = statement.executeQuery()) {
                List<User> friends = new ArrayList<>();
                while (result.next()) {
                    friends.add(new User(
                            result.getObject("id", UUID.class),
                            result.getString("login"),
                            result.getString("referral_code"),
                            result.getObject("invited_by_id", UUID.class)
                    ));
                }
                return friends;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Не удалось получить список друзей", exception);
        }
    }

    private static void bindPair(PreparedStatement statement, UUID userId, UUID otherUserId) throws SQLException {
        statement.setObject(1, userId);
        statement.setObject(2, otherUserId);
        statement.setObject(3, userId);
        statement.setObject(4, otherUserId);
    }

    static void insertFriendship(Connection connection, UUID userId, UUID friendId) throws SQLException {
        try (var statement = connection.prepareStatement(INSERT_FRIENDSHIP_SQL)) {
            bindPair(statement, userId, friendId);
            statement.executeUpdate();
        }
    }

    @Override
    public boolean deleteFriendship(UUID userId, UUID friendId) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(DELETE_FRIENDSHIP_SQL)) {
            bindPair(statement, userId, friendId);
            return statement.executeUpdate() > 0;
        } catch (SQLException exception) {
            throw new IllegalStateException("Не удалось удалить дружескую связь", exception);
        }
    }

    @Override
    public boolean existsBetween(UUID userId, UUID otherUserId) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(EXISTS_FRIENDSHIP_SQL)) {
            bindPair(statement, userId, otherUserId);
            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Не удалось проверить дружескую связь", exception);
        }
    }
}
