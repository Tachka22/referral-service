package ru.hackathon.common.http;

import io.javalin.Javalin;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.hackathon.dto.error.ErrorResponse;

public final class ErrorHandlers {
    private static final Logger LOG = LoggerFactory.getLogger(ErrorHandlers.class);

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
        app.exception(Exception.class, (exception, ctx) -> {
            LOG.error("Необработанная ошибка HTTP-запроса", exception);
            ctx.status(500).json(new ErrorResponse("INTERNAL_SERVER_ERROR", "Внутренняя ошибка сервера"));
        });
    }
}
