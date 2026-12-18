package ru.hackathon.controller;

import com.google.inject.Inject;
import io.javalin.http.Context;
import ru.hackathon.common.http.BadRequestException;
import ru.hackathon.common.http.CurrentUserResolver;
import ru.hackathon.dto.friendrequest.FriendRequestResponse;
import ru.hackathon.dto.friendrequest.IncomingRequestResponse;
import ru.hackathon.dto.friendrequest.OutgoingRequestResponse;
import ru.hackathon.dto.friendrequest.SendFriendRequest;
import ru.hackathon.service.FriendRequestService;

import java.util.UUID;

public final class FriendRequestController {
    private final FriendRequestService friendRequestService;
    private final CurrentUserResolver currentUser;

    @Inject
    public FriendRequestController(FriendRequestService friendRequestService, CurrentUserResolver currentUser) {
        this.friendRequestService = friendRequestService;
        this.currentUser = currentUser;
    }

    public void send(Context ctx) {
        var senderId = currentUser.resolve(ctx);
        var body = ctx.bodyValidator(SendFriendRequest.class).getOrThrow(errors ->
                new BadRequestException("INVALID_REQUEST", "Передайте JSON с ID получателя в поле recipientId. ID должен быть в формате UUID"));
        var request = friendRequestService.send(senderId, body.recipientId());
        ctx.status(200).json(new FriendRequestResponse(request.id(), request.status()));
    }

    public void incoming(Context ctx) {
        var result = friendRequestService.incoming(currentUser.resolve(ctx)).stream()
                .map(request -> new IncomingRequestResponse(request.id(), request.senderId(), request.status()))
                .toList();
        ctx.status(200).json(result);
    }

    public void outgoing(Context ctx) {
        var result = friendRequestService.outgoing(currentUser.resolve(ctx)).stream()
                .map(request -> new OutgoingRequestResponse(request.id(), request.recipientId(), request.status()))
                .toList();
        ctx.status(200).json(result);
    }

    public void accept(Context ctx) {
        var result = friendRequestService.accept(currentUser.resolve(ctx), requestId(ctx));
        ctx.status(200).json(new FriendRequestResponse(result.id(), result.status()));
    }

    public void reject(Context ctx) {
        var result = friendRequestService.reject(currentUser.resolve(ctx), requestId(ctx));
        ctx.status(200).json(new FriendRequestResponse(result.id(), result.status()));
    }

    public void cancel(Context ctx) {
        var result = friendRequestService.cancel(currentUser.resolve(ctx), requestId(ctx));
        ctx.status(200).json(new FriendRequestResponse(result.id(), result.status()));
    }

    private static UUID requestId(Context ctx) {
        try {
            return UUID.fromString(ctx.pathParam("requestId"));
        } catch (IllegalArgumentException exception) {
            throw new BadRequestException("INVALID_REQUEST_ID", "ID заявки должен быть корректным UUID");
        }
    }
}
