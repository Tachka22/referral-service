package ru.hackathon.dto.user;

import java.util.UUID;

public record UserResponse(UUID id, String login, String referralCode, UUID invitedById) {
}
