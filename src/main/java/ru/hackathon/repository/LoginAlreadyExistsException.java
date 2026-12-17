package ru.hackathon.repository;

public final class LoginAlreadyExistsException extends RuntimeException {
    public LoginAlreadyExistsException() {
        super("Логин уже существует");
    }
}
