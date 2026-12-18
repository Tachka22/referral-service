package ru.hackathon.model;

import com.fasterxml.jackson.annotation.JsonValue;

public enum RequestStatus {
    PENDING("pending"),
    ACCEPTED("accepted"),
    REJECTED("rejected"),
    CANCELLED("cancelled");

    private final String value;

    RequestStatus(String value) {
        this.value = value;
    }

    @JsonValue
    public String value() {
        return value;
    }

    public static RequestStatus fromValue(String value) {
        return switch (value) {
            case "pending" -> PENDING;
            case "accepted" -> ACCEPTED;
            case "rejected" -> REJECTED;
            case "cancelled" -> CANCELLED;
            default -> throw new IllegalArgumentException("Неизвестный статус заявки: " + value);
        };
    }
}
