package ru.hackathon.controller;

import com.google.inject.Inject;
import io.javalin.http.Context;
import ru.hackathon.common.http.BadRequestException;
import ru.hackathon.common.http.CurrentUserResolver;
import ru.hackathon.dto.user.UserResponse;
import ru.hackathon.model.User;
import ru.hackathon.service.UserService;

import java.util.UUID;

public final class UserController {
    private final UserService users;
    private final CurrentUserResolver currentUser;

    @Inject
    public UserController(UserService users, CurrentUserResolver currentUser) {
        this.users = users;
        this.currentUser = currentUser;
    }

    public void me(Context ctx) {
        ctx.json(toResponse(users.requireCurrentUser(currentUser.resolve(ctx))));
    }

    public void byId(Context ctx) {
        var currentUserId = currentUser.resolve(ctx);
        var requestedId = userId(ctx);
        ctx.json(toResponse(users.requireAccessToUser(currentUserId, requestedId)));
    }

    public void getReferralCode(Context ctx) {
        UUID userId = currentUser.resolve(ctx);
        ctx.json(users.getReferralCode(userId));
    }

    public void getInviter(Context ctx) {
        UUID userId = currentUser.resolve(ctx);
        ctx.json(users.getInviter(userId));
    }

    public void getReferrals(Context ctx) {
        UUID userId = currentUser.resolve(ctx);
        ctx.json(users.getReferrals(userId));
    }

    private static UserResponse toResponse(User user) {
        return new UserResponse(user.id(), user.login(), user.referralCode(), user.invitedById());
    }

    private static UUID userId(Context ctx) {
        try {
            return UUID.fromString(ctx.pathParam("id"));
        } catch (IllegalArgumentException exception) {
            throw new BadRequestException("INVALID_USER_ID", "ID пользователя должен быть корректным UUID");
        }
    }
}
