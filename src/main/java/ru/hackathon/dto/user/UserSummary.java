package ru.hackathon.dto.user;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.UUID;

public record UserSummary(
        @JsonProperty("userId") UUID userId,
        String login
) {}