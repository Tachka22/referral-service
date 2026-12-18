package ru.hackathon.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.hackathon.common.http.BadRequestException;
import ru.hackathon.common.http.ConflictException;
import ru.hackathon.common.http.NotFoundException;
import ru.hackathon.model.FriendRequest;
import ru.hackathon.model.RequestStatus;
import ru.hackathon.model.User;
import ru.hackathon.repository.FriendRequestRepository;
import ru.hackathon.repository.FriendshipRepository;
import ru.hackathon.support.InMemoryUserRepository;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FriendRequestServiceTest {
    private static final UUID U1 = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID U2 = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final UUID U3 = UUID.fromString("00000000-0000-0000-0000-000000000003");

    private final InMemoryUserRepository users = new InMemoryUserRepository();
    private final TestFriendRequestRepository requests = new TestFriendRequestRepository();
    private final Set<Set<UUID>> friends = new HashSet<>();
    private final FriendRequestService service = new FriendRequestService(
            new UserService(users), users, requests,
            new FriendshipRepository() {
                @Override
                public List<User> findFriends(UUID userId) {
                    return List.of();
                }

                @Override
                public boolean deleteFriendship(UUID userId, UUID friendId) {
                    return friends.remove(Set.of(userId, friendId));
                }

                @Override
                public boolean existsBetween(UUID userId, UUID otherUserId) {
                    return friends.contains(Set.of(userId, otherUserId));
                }
            });

    @BeforeEach
    void setUp() {
        users.put(new User(U1, "user1", "DEMO0001", null));
        users.put(new User(U2, "user2", "DEMO0002", U1));
        users.put(new User(U3, "user3", "DEMO0003", null));
    }

    @Test
    void invalidOperationsLeaveDataUnchanged() {
        assertEquals("SELF_FRIEND_REQUEST",
                assertThrows(BadRequestException.class, () -> service.send(U1, U1)).code());
        assertEquals("RECIPIENT_NOT_FOUND",
                assertThrows(NotFoundException.class, () -> service.send(U1, UUID.randomUUID())).code());
        assertEquals("NOT_FOUND",
                assertThrows(NotFoundException.class, () -> service.send(UUID.randomUUID(), U2)).code());
        assertTrue(requests.items.isEmpty());
        assertTrue(friends.isEmpty());
        assertEquals(3, users.size());
    }

    @Test
    void rejectsRequestsBetweenFriendsInBothDirections() {
        friends.add(Set.of(U1, U3));
        assertEquals("ALREADY_FRIENDS",
                assertThrows(ConflictException.class, () -> service.send(U1, U3)).code());
        assertEquals("ALREADY_FRIENDS",
                assertThrows(ConflictException.class, () -> service.send(U3, U1)).code());
        assertTrue(requests.items.isEmpty());
        assertEquals(1, friends.size());
    }

    @Test
    void allowsNewRequestAfterRejectionAndPreservesHistory() {
        var closed = new FriendRequest(UUID.randomUUID(), U1, U2, RequestStatus.REJECTED);
        requests.items.add(closed);

        var created = service.send(U1, U2);

        assertNotEquals(closed.id(), created.id());
        assertEquals(RequestStatus.PENDING, created.status());
        assertEquals(2, requests.items.size());
        assertEquals(1, requests.items.stream().filter(request -> request.status() == RequestStatus.PENDING).count());
        assertTrue(requests.items.contains(closed));
    }

    private final class TestFriendRequestRepository implements FriendRequestRepository {
        private final List<FriendRequest> items = new ArrayList<>();

        @Override
        public Optional<FriendRequest> findById(UUID requestId) {
            return items.stream().filter(request -> request.id().equals(requestId)).findFirst();
        }

        @Override
        public Optional<FriendRequest> findPendingBetween(UUID firstUserId, UUID secondUserId) {
            return items.stream()
                    .filter(request -> request.status() == RequestStatus.PENDING)
                    .filter(request -> request.senderId().equals(firstUserId) && request.recipientId().equals(secondUserId)
                            || request.senderId().equals(secondUserId) && request.recipientId().equals(firstUserId))
                    .findFirst();
        }

        @Override
        public Optional<FriendRequest> tryCreatePending(UUID id, UUID senderId, UUID recipientId) {
            if (findPendingBetween(senderId, recipientId).isPresent()) return Optional.empty();
            var request = new FriendRequest(id, senderId, recipientId, RequestStatus.PENDING);
            items.add(request);
            return Optional.of(request);
        }

        @Override
        public List<FriendRequest> findIncomingPending(UUID recipientId) {
            return items.stream()
                    .filter(request -> request.recipientId().equals(recipientId) && request.status() == RequestStatus.PENDING)
                    .toList();
        }

        @Override
        public List<FriendRequest> findOutgoing(UUID senderId) {
            return items.stream().filter(request -> request.senderId().equals(senderId)).toList();
        }

        @Override
        public FriendRequest accept(UUID requestId, UUID recipientId) {
            var request = changeStatus(requestId, RequestStatus.ACCEPTED);
            friends.add(Set.of(request.senderId(), request.recipientId()));
            return request;
        }

        @Override
        public FriendRequest reject(UUID requestId, UUID recipientId) {
            return changeStatus(requestId, RequestStatus.REJECTED);
        }

        @Override
        public FriendRequest cancel(UUID requestId, UUID senderId) {
            return changeStatus(requestId, RequestStatus.CANCELLED);
        }

        private FriendRequest changeStatus(UUID requestId, RequestStatus status) {
            for (int index = 0; index < items.size(); index++) {
                var request = items.get(index);
                if (request.id().equals(requestId)) {
                    if (request.status() != RequestStatus.PENDING) return request;
                    var updated = new FriendRequest(
                            request.id(), request.senderId(), request.recipientId(), status);
                    items.set(index, updated);
                    return updated;
                }
            }
            throw new IllegalStateException("Заявка не найдена");
        }
    }
}
