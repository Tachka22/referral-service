package ru.hackathon.common.http;

public class BadRequestException extends RuntimeException {

    private final String code;

    public BadRequestException(String message) {
        this("BAD_REQUEST", message);
    }

    public BadRequestException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}