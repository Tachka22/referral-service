package ru.hackathon.config;

import com.google.inject.Inject;
import ru.hackathon.controller.UserController;
import io.javalin.Javalin;

public final class Routes {
    private final UserController userController;

    @Inject
    public Routes(UserController userController) {
        this.userController = userController;
    }

    public void register(Javalin app) {
        app.get("/health", ctx -> ctx.json(java.util.Map.of("status", "ok")));
        app.get("/me", userController::me);
        app.get("/users/{id}", userController::byId);
    }
}
