package ru.hackathon;

import io.javalin.Javalin;
import com.google.inject.Guice;
import ru.hackathon.config.AppModule;
import ru.hackathon.config.Routes;
import ru.hackathon.common.http.ErrorHandlers;

public final class Main {
    private Main() { }

    public static void main(String[] args) {
        var app = Javalin.create(config -> config.showJavalinBanner = false);
        ErrorHandlers.register(app);
        Guice.createInjector(new AppModule()).getInstance(Routes.class).register(app);
        app.start(Integer.parseInt(env("PORT", "8080")));
    }

    private static String env(String name, String fallback) {
        var value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }
}
