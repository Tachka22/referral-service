package ru.hackathon.common.http;

public final class ForbiddenException extends RuntimeException {
    public ForbiddenException(String message) { super(message); }
}
