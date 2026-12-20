package ru.hackathon.controller;

import com.google.inject.Inject;
import io.javalin.http.Context;
import ru.hackathon.common.http.BadRequestException;
import ru.hackathon.common.http.CurrentUserResolver;
import ru.hackathon.service.FriendService;

import java.util.UUID;

public final class FriendController {

    private final FriendService friendService;
    private final CurrentUserResolver currentUser;

    @Inject
    public FriendController(FriendService friendService,
                            CurrentUserResolver currentUser) {
        this.friendService = friendService;
        this.currentUser = currentUser;
    }

    public void getFriends(Context ctx) {
        UUID userId = currentUser.resolve(ctx);
        ctx.json(friendService.getFriends(userId));
    }

    public void deleteFriend(Context ctx) {
        UUID userId = currentUser.resolve(ctx);
        UUID friendId;
        try {
            friendId = UUID.fromString(ctx.pathParam("friendId"));
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("INVALID_FRIEND_ID", "ID друга должен быть корректным UUID");
        }
        friendService.deleteFriend(userId, friendId);
        ctx.status(204);
        ctx.res().setContentType(null);
    }
}
