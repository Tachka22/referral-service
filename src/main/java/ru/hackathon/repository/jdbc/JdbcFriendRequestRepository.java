package ru.hackathon.repository.jdbc;

import com.google.inject.Inject;
import ru.hackathon.model.FriendRequest;
import ru.hackathon.model.RequestStatus;
import ru.hackathon.repository.FriendRequestRepository;

import javax.sql.DataSource;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class JdbcFriendRequestRepository implements FriendRequestRepository {
    private static final String COLUMNS = "id, sender_id, recipient_id, status";
    private static final String FIND_PENDING_SQL = "SELECT " + COLUMNS + """
             FROM friend_requests WHERE status = 'pending'
            AND ((sender_id = ? AND recipient_id = ?) OR (sender_id = ? AND recipient_id = ?))
            """;
    private static final String INSERT_SQL = """
            INSERT INTO friend_requests (id, sender_id, recipient_id, status)
            VALUES (?, ?, ?, 'pending')
            ON CONFLICT (LEAST(sender_id, recipient_id), GREATEST(sender_id, recipient_id))
                WHERE status = 'pending' DO NOTHING
            RETURNING
            """ + COLUMNS;
    private static final String INCOMING_SQL = "SELECT " + COLUMNS + """
             FROM friend_requests WHERE recipient_id = ? AND status = 'pending' ORDER BY id
            """;
    private static final String OUTGOING_SQL = "SELECT " + COLUMNS + """
             FROM friend_requests WHERE sender_id = ? ORDER BY id
            """;

    private final DataSource dataSource;

    @Inject
    public JdbcFriendRequestRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Optional<FriendRequest> findPendingBetween(UUID firstUserId, UUID secondUserId) {
        try (var connection = dataSource.getConnection();
             var statement = connection.prepareStatement(FIND_PENDING_SQL)) {
            statement.setObject(1, firstUserId);
            statement.setObject(2, secondUserId);
            statement.setObject(3, secondUserId);
            statement.setObject(4, firstUserId);
            try (var result = statement.executeQuery()) {
                return result.next() ? Optional.of(mapRequest(result)) : Optional.empty();
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Не удалось загрузить открытую заявку из базы данных", exception);
        }
    }

    @Override
    public Optional<FriendRequest> tryCreatePending(UUID id, UUID senderId, UUID recipientId) {
        try (var connection = dataSource.getConnection();
             var statement = connection.prepareStatement(INSERT_SQL)) {
            statement.setObject(1, id);
            statement.setObject(2, senderId);
            statement.setObject(3, recipientId);
            try (var result = statement.executeQuery()) {
                return result.next() ? Optional.of(mapRequest(result)) : Optional.empty();
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Не удалось сохранить заявку в друзья", exception);
        }
    }

    @Override
    public List<FriendRequest> findIncomingPending(UUID recipientId) {
        return findAll(INCOMING_SQL, recipientId);
    }

    @Override
    public List<FriendRequest> findOutgoing(UUID senderId) {
        return findAll(OUTGOING_SQL, senderId);
    }

    private List<FriendRequest> findAll(String sql, UUID userId) {
        try (var connection = dataSource.getConnection();
             var statement = connection.prepareStatement(sql)) {
            statement.setObject(1, userId);
            try (var result = statement.executeQuery()) {
                var requests = new ArrayList<FriendRequest>();
                while (result.next()) {
                    requests.add(mapRequest(result));
                }
                return List.copyOf(requests);
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Не удалось загрузить список заявок из базы данных", exception);
        }
    }

    private static FriendRequest mapRequest(ResultSet result) throws SQLException {
        return new FriendRequest(
                result.getObject("id", UUID.class),
                result.getObject("sender_id", UUID.class),
                result.getObject("recipient_id", UUID.class),
                RequestStatus.fromValue(result.getString("status")));
    }
}
