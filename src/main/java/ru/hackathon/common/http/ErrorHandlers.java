package ru.hackathon.common.http;

import io.javalin.Javalin;
import ru.hackathon.dto.error.ErrorResponse;

public final class ErrorHandlers {
    private ErrorHandlers() {
    }

    public static void register(Javalin app) {
        app.exception(BadRequestException.class,
                (exception, ctx) -> ctx.status(400).json(new ErrorResponse(exception.code(), exception.getMessage())));
        app.exception(UnauthorizedException.class,
                (exception, ctx) -> ctx.status(401).json(new ErrorResponse("UNAUTHORIZED", exception.getMessage())));
        app.exception(ForbiddenException.class,
                (exception, ctx) -> ctx.status(403).json(new ErrorResponse("FORBIDDEN", exception.getMessage())));
        app.exception(NotFoundException.class,
                (exception, ctx) -> ctx.status(404).json(new ErrorResponse(exception.code(), exception.getMessage())));
        app.exception(ConflictException.class,
                (exception, ctx) -> ctx.status(409).json(new ErrorResponse(exception.code(), exception.getMessage())));
    }
}
