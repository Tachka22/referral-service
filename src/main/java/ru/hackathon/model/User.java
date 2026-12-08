package ru.hackathon.model;

import java.util.UUID;

public record User(UUID id, String login, String referralCode, UUID invitedById) {
}
