package ru.hackathon.dto.user;

import java.util.List;
import java.util.UUID;

public record ReferralsResponse(List<Item> items, int total) {
    public record Item(UUID id, String login) {}
}