package ru.hackathon.config;

import com.google.inject.Inject;
import ru.hackathon.controller.RegistrationController;
import ru.hackathon.controller.UserController;
import io.javalin.Javalin;

public final class Routes {
    private final UserController userController;
    private final RegistrationController registrationController;

    @Inject
    public Routes(UserController userController, RegistrationController registrationController) {
        this.userController = userController;
        this.registrationController = registrationController;
    }

    public void register(Javalin app) {
        app.get("/health", ctx -> ctx.json(java.util.Map.of("status", "ok")));
        app.post("/api/register", registrationController::register);
        app.post("/api/register/join", registrationController::registerByInvite);
        app.get("/me", userController::me);
        app.get("/users/{id}", userController::byId);
    }
}
