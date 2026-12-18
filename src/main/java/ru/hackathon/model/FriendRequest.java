package ru.hackathon.model;

import java.util.UUID;

public record FriendRequest(UUID id, UUID senderId, UUID recipientId, RequestStatus status) {
}
