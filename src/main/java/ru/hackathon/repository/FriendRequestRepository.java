package ru.hackathon.repository;

import ru.hackathon.model.FriendRequest;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FriendRequestRepository {
    Optional<FriendRequest> findPendingBetween(UUID firstUserId, UUID secondUserId);

    Optional<FriendRequest> tryCreatePending(UUID id, UUID senderId, UUID recipientId);

    List<FriendRequest> findIncomingPending(UUID recipientId);

    List<FriendRequest> findOutgoing(UUID senderId);
}
