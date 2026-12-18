package ru.hackathon.config;

import com.google.inject.Inject;
import io.javalin.Javalin;
import ru.hackathon.controller.FriendController;
import ru.hackathon.controller.FriendRequestController;
import ru.hackathon.controller.RegistrationController;
import ru.hackathon.controller.UserController;

public final class Routes {
    private final UserController userController;
    private final RegistrationController registrationController;
    private final FriendRequestController friendRequestController;
    private final FriendController friendController;

    @Inject
    public Routes(UserController userController,
                  RegistrationController registrationController,
                  FriendRequestController friendRequestController,
                  FriendController friendController) {
        this.userController = userController;
        this.registrationController = registrationController;
        this.friendRequestController = friendRequestController;
        this.friendController = friendController;
    }

    public void register(Javalin app) {
        app.get("/health", ctx -> ctx.json(java.util.Map.of("status", "ok")));
        app.post("/api/register", registrationController::register);
        app.post("/api/register/join", registrationController::registerByInvite);
        app.post("/api/friend-requests", friendRequestController::send);
        app.post("/api/friend-requests/{requestId}/accept", friendRequestController::accept);
        app.post("/api/friend-requests/{requestId}/reject", friendRequestController::reject);
        app.post("/api/friend-requests/{requestId}/cancel", friendRequestController::cancel);
        app.get("/api/me/friend-requests/incoming", friendRequestController::incoming);
        app.get("/api/me/friend-requests/outgoing", friendRequestController::outgoing);
        app.get("/api/me/referral-code", userController::getReferralCode);
        app.get("/api/me/inviter", userController::getInviter);
        app.get("/api/me/referrals", userController::getReferrals);
        app.get("/api/me/friends", friendController::getFriends);
        app.delete("/api/me/friends/{friendId}", friendController::deleteFriend);
        app.get("/me", userController::me);
        app.get("/users/{id}", userController::byId);
    }
}
