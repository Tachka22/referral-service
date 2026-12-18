package ru.hackathon.repository.jdbc;

import com.google.inject.Inject;
import ru.hackathon.repository.FriendshipRepository;

import javax.sql.DataSource;
import java.sql.SQLException;
import java.util.UUID;

public final class JdbcFriendshipRepository implements FriendshipRepository {
    private static final String EXISTS_SQL = """
            SELECT 1 FROM friendships
            WHERE (first_user_id = ? AND second_user_id = ?)
               OR (first_user_id = ? AND second_user_id = ?)
            """;

    private final DataSource dataSource;

    @Inject
    public JdbcFriendshipRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public boolean existsBetween(UUID firstUserId, UUID secondUserId) {
        try (var connection = dataSource.getConnection();
             var statement = connection.prepareStatement(EXISTS_SQL)) {
            statement.setObject(1, firstUserId);
            statement.setObject(2, secondUserId);
            statement.setObject(3, secondUserId);
            statement.setObject(4, firstUserId);
            try (var result = statement.executeQuery()) {
                return result.next();
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Не удалось проверить, есть ли пользователи друг у друга в друзьях", exception);
        }
    }
}
