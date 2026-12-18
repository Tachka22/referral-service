package ru.hackathon.common.http;

import io.javalin.http.Context;

import java.util.UUID;

public final class CurrentUserResolver {
    public static final String HEADER = "X-User-Id";

    public UUID resolve(Context context) {
        var value = context.header(HEADER);
        if (value == null || value.isBlank()) {
            throw new UnauthorizedException("Требуется заголовок X-User-Id");
        }
        try {
            return UUID.fromString(value.trim());
        } catch (IllegalArgumentException exception) {
            throw new UnauthorizedException("Заголовок X-User-Id должен содержать корректный UUID");
        }
    }
}
