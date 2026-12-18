package ru.hackathon.dto.friendrequest;

import ru.hackathon.model.RequestStatus;

import java.util.UUID;

public record OutgoingRequestResponse(UUID id, UUID recipientId, RequestStatus status) {
}
