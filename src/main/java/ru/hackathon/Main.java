package ru.hackathon;

import io.javalin.Javalin;
import com.google.inject.Guice;
import ru.hackathon.config.AppModule;
import ru.hackathon.config.Routes;
import ru.hackathon.common.http.ForbiddenException;
import ru.hackathon.common.http.UnauthorizedException;

public final class Main {
    private Main() { }

    public static void main(String[] args) {
        var app = Javalin.create(config -> config.showJavalinBanner = false);
        app.exception(UnauthorizedException.class, (exception, ctx) -> ctx.status(401).json(error(exception.getMessage())));
        app.exception(ForbiddenException.class, (exception, ctx) -> ctx.status(403).json(error(exception.getMessage())));
        Guice.createInjector(new AppModule()).getInstance(Routes.class).register(app);
        app.start(Integer.parseInt(env("PORT", "8080")));
    }

    private static String env(String name, String fallback) {
        var value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }

    private static java.util.Map<String, String> error(String message) {
        return java.util.Map.of("error", message);
    }
}
