package ru.hackathon.dto.friendrequest;

import ru.hackathon.model.RequestStatus;

import java.util.UUID;

public record FriendRequestResponse(UUID id, RequestStatus status) {
}
