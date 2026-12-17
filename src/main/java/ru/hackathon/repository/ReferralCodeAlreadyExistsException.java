package ru.hackathon.repository;

public final class ReferralCodeAlreadyExistsException extends RuntimeException {
    public ReferralCodeAlreadyExistsException() {
        super("Реферальный код уже существует");
    }
}
