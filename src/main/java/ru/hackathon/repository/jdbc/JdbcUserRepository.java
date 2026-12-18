package ru.hackathon.repository.jdbc;

import com.google.inject.Inject;
import org.postgresql.util.PSQLException;
import ru.hackathon.model.User;
import ru.hackathon.repository.LoginAlreadyExistsException;
import ru.hackathon.repository.ReferralCodeAlreadyExistsException;
import ru.hackathon.repository.UserRepository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
<<<<<<< HEAD
import java.util.ArrayList;
import java.util.List;
=======
>>>>>>> origin/master
import java.util.Optional;
import java.util.UUID;

public final class JdbcUserRepository implements UserRepository {
    private static final String USER_COLUMNS = "id, login, referral_code, invited_by_id";
    private static final String SELECT_BY_ID_SQL =
            "SELECT " + USER_COLUMNS + " FROM users WHERE id = ?";
    private static final String SELECT_BY_REFERRAL_CODE_SQL =
            "SELECT " + USER_COLUMNS + " FROM users WHERE referral_code = ?";
<<<<<<< HEAD
    private static final String SELECT_REFERRALS_SQL =
            "SELECT " + USER_COLUMNS + " FROM users WHERE invited_by_id = ? ORDER BY login";
=======
>>>>>>> origin/master
    private static final String INSERT_SQL =
            "INSERT INTO users (id, login, referral_code, invited_by_id) VALUES (?, ?, ?, ?)";

    private final DataSource dataSource;

    @Inject
    public JdbcUserRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Optional<User> findById(UUID id) {
        return findOne(SELECT_BY_ID_SQL, id);
    }

    @Override
    public Optional<User> findByReferralCode(String referralCode) {
        return findOne(SELECT_BY_REFERRAL_CODE_SQL, referralCode);
    }

    @Override
<<<<<<< HEAD
    public List<User> findReferralsByInviterId(UUID inviterId) {
        try (var connection = dataSource.getConnection();
             var statement = connection.prepareStatement(SELECT_REFERRALS_SQL)) {
            statement.setObject(1, inviterId);
            try (var result = statement.executeQuery()) {
                var users = new ArrayList<User>();
                while (result.next()) {
                    users.add(mapUser(result));
                }
                return users;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Не удалось найти приглашённых пользователей", exception);
        }
    }

    @Override
=======
>>>>>>> origin/master
    public boolean existsByLogin(String login) {
        return exists("SELECT 1 FROM users WHERE login = ?", login);
    }

    @Override
    public boolean existsByReferralCode(String referralCode) {
        return exists("SELECT 1 FROM users WHERE referral_code = ?", referralCode);
    }

    @Override
    public User create(User user) {
        try (var connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                insert(connection, user);
                connection.commit();
                return user;
            } catch (SQLException exception) {
                rollbackQuietly(connection, exception);
                if (isUniqueViolation(exception)) {
                    var constraint = constraintName(exception);
                    if (isLoginConstraint(constraint, exception)) {
                        throw new LoginAlreadyExistsException();
                    }
                    if (isReferralCodeConstraint(constraint, exception)) {
                        throw new ReferralCodeAlreadyExistsException();
                    }
                }
                throw new IllegalStateException("Не удалось создать пользователя", exception);
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Не удалось создать пользователя", exception);
        }
    }

    private void insert(Connection connection, User user) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(INSERT_SQL)) {
            statement.setObject(1, user.id());
            statement.setString(2, user.login());
            statement.setString(3, user.referralCode());
            if (user.invitedById() == null) {
                statement.setNull(4, Types.OTHER);
            } else {
                statement.setObject(4, user.invitedById());
            }
            statement.executeUpdate();
        }
    }

    private Optional<User> findOne(String sql, Object value) {
        try (var connection = dataSource.getConnection();
             var statement = connection.prepareStatement(sql)) {
            statement.setObject(1, value);
            try (var result = statement.executeQuery()) {
                if (!result.next()) return Optional.empty();
                return Optional.of(mapUser(result));
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Не удалось найти пользователя", exception);
        }
    }

    private boolean exists(String sql, String value) {
        try (var connection = dataSource.getConnection();
             var statement = connection.prepareStatement(sql)) {
            statement.setString(1, value);
            try (var result = statement.executeQuery()) {
                return result.next();
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Не удалось проверить существование пользователя", exception);
        }
    }

    private static User mapUser(ResultSet result) throws SQLException {
        return new User(
                result.getObject("id", UUID.class),
                result.getString("login"),
                result.getString("referral_code"),
                result.getObject("invited_by_id", UUID.class));
    }

    private static void rollbackQuietly(Connection connection, SQLException cause) {
        try {
            connection.rollback();
        } catch (SQLException rollbackException) {
            cause.addSuppressed(rollbackException);
        }
    }

    private static boolean isUniqueViolation(SQLException exception) {
        return "23505".equals(exception.getSQLState());
    }

    private static String constraintName(SQLException exception) {
        if (exception instanceof PSQLException psqlException
                && psqlException.getServerErrorMessage() != null) {
            return psqlException.getServerErrorMessage().getConstraint();
        }
        return null;
    }

    private static boolean isLoginConstraint(String constraint, SQLException exception) {
        if (constraint != null) {
            return constraint.contains("login");
        }
        return exception.getMessage() != null && exception.getMessage().contains("login");
    }

    private static boolean isReferralCodeConstraint(String constraint, SQLException exception) {
        if (constraint != null) {
            return constraint.contains("referral_code");
        }
        return exception.getMessage() != null && exception.getMessage().contains("referral_code");
    }
<<<<<<< HEAD
}
=======
}
>>>>>>> origin/master
