package ru.hackathon.dto.user;

import java.util.UUID;

public record RegisterResponse(UUID id, String referralCode, UUID invitedById) {
}
