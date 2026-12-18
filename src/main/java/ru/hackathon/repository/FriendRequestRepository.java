package ru.hackathon.repository;

import ru.hackathon.model.FriendRequest;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FriendRequestRepository {
    Optional<FriendRequest> findById(UUID requestId);

    Optional<FriendRequest> findPendingBetween(UUID firstUserId, UUID secondUserId);

    Optional<FriendRequest> tryCreatePending(UUID id, UUID senderId, UUID recipientId);

    List<FriendRequest> findIncomingPending(UUID recipientId);

    List<FriendRequest> findOutgoing(UUID senderId);

    FriendRequest accept(UUID requestId, UUID recipientId);

    FriendRequest reject(UUID requestId, UUID recipientId);

    FriendRequest cancel(UUID requestId, UUID senderId);
}
