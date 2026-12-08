package ru.hackathon.repository.jdbc;

import com.google.inject.Inject;
import ru.hackathon.model.User;
import ru.hackathon.repository.UserRepository;

import javax.sql.DataSource;
import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;

public final class JdbcUserRepository implements UserRepository {
    private final DataSource dataSource;

    @Inject
    public JdbcUserRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Optional<User> findById(UUID id) {
        var sql = "SELECT id, login, referral_code, invited_by_id FROM users WHERE id = ?";
        try (var connection = dataSource.getConnection(); var statement = connection.prepareStatement(sql)) {
            statement.setObject(1, id);
            try (var result = statement.executeQuery()) {
                if (!result.next()) return Optional.empty();
                return Optional.of(new User(
                        result.getObject("id", UUID.class),
                        result.getString("login"),
                        result.getString("referral_code"),
                        result.getObject("invited_by_id", UUID.class)));
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Не удалось найти пользователя", exception);
        }
    }
}
