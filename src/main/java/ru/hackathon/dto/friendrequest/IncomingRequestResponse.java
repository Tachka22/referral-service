package ru.hackathon.dto.friendrequest;

import ru.hackathon.model.RequestStatus;

import java.util.UUID;

public record IncomingRequestResponse(UUID id, UUID senderId, RequestStatus status) {
}
