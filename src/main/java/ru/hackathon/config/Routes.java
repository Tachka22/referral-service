package ru.hackathon.config;

import com.google.inject.Inject;
import ru.hackathon.controller.FriendRequestController;
import ru.hackathon.controller.RegistrationController;
import ru.hackathon.controller.UserController;
import io.javalin.Javalin;

public final class Routes {
    private final UserController userController;
    private final RegistrationController registrationController;
    private final FriendRequestController friendRequestController;

    @Inject
    public Routes(UserController userController, RegistrationController registrationController,
                  FriendRequestController friendRequestController) {
        this.userController = userController;
        this.registrationController = registrationController;
        this.friendRequestController = friendRequestController;
    }

    public void register(Javalin app) {
        app.get("/health", ctx -> ctx.json(java.util.Map.of("status", "ok")));
        app.post("/api/register", registrationController::register);
        app.post("/api/register/join", registrationController::registerByInvite);
        app.post("/api/friend-requests", friendRequestController::send);
        app.get("/api/me/friend-requests/incoming", friendRequestController::incoming);
        app.get("/api/me/friend-requests/outgoing", friendRequestController::outgoing);
        app.get("/me", userController::me);
        app.get("/users/{id}", userController::byId);
    }
}
