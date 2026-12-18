package ru.hackathon.service;

import com.google.inject.Inject;
import ru.hackathon.common.http.BadRequestException;
import ru.hackathon.common.http.ConflictException;
import ru.hackathon.common.http.ForbiddenException;
import ru.hackathon.common.http.NotFoundException;
import ru.hackathon.model.FriendRequest;
import ru.hackathon.model.RequestStatus;
import ru.hackathon.repository.FriendRequestRepository;
import ru.hackathon.repository.FriendshipRepository;
import ru.hackathon.repository.UserRepository;

import java.util.List;
import java.util.UUID;

public final class FriendRequestService {
    private static final int MAX_SEND_ATTEMPTS = 3;

    private final UserService currentUsers;
    private final UserRepository users;
    private final FriendRequestRepository requests;
    private final FriendshipRepository friendships;

    @Inject
    public FriendRequestService(UserService currentUsers, UserRepository users,
                                FriendRequestRepository requests, FriendshipRepository friendships) {
        this.currentUsers = currentUsers;
        this.users = users;
        this.requests = requests;
        this.friendships = friendships;
    }

    public FriendRequest send(UUID senderId, UUID recipientId) {
        currentUsers.requireCurrentUser(senderId);
        if (recipientId == null) {
            throw new BadRequestException("RECIPIENT_REQUIRED", "Укажите ID получателя");
        }
        if (senderId.equals(recipientId)) {
            throw new BadRequestException("SELF_FRIEND_REQUEST", "Нельзя отправить заявку самому себе");
        }
        if (users.findById(recipientId).isEmpty()) {
            throw new NotFoundException("RECIPIENT_NOT_FOUND", "Получатель не найден");
        }

        for (int attempt = 0; attempt < MAX_SEND_ATTEMPTS; attempt++) {
            if (friendships.existsBetween(senderId, recipientId)) {
                throw new ConflictException("ALREADY_FRIENDS", "Вы уже в друзьях у этого пользователя");
            }
            var pending = requests.findPendingBetween(senderId, recipientId);
            if (pending.isPresent()) {
                var existing = pending.get();
                if (existing.senderId().equals(senderId)) {
                    return existing;
                }
                throw new ConflictException("INCOMING_REQUEST_EXISTS", "Этот пользователь уже отправил вам заявку в друзья");
            }
            var created = requests.tryCreatePending(UUID.randomUUID(), senderId, recipientId);
            if (created.isPresent()) {
                return created.get();
            }
            // Вставка не выполнена из-за другой открытой заявки.
            // Если остались попытки, повторяем проверки с начала цикла.
        }
        throw new ConflictException("REQUEST_STATE_CHANGED", "Не удалось отправить заявку из-за одновременных запросов. Попробуйте ещё раз");
    }

    public List<FriendRequest> incoming(UUID currentUserId) {
        currentUsers.requireCurrentUser(currentUserId);
        return requests.findIncomingPending(currentUserId);
    }

    public List<FriendRequest> outgoing(UUID currentUserId) {
        currentUsers.requireCurrentUser(currentUserId);
        return requests.findOutgoing(currentUserId);
    }

    public FriendRequest accept(UUID currentUserId, UUID requestId) {
        currentUsers.requireCurrentUser(currentUserId);
        var request = findRequest(requestId);
        requireRecipient(request, currentUserId);
        if (request.status() == RequestStatus.ACCEPTED) {
            return request;
        }
        if (request.status() != RequestStatus.PENDING) {
            throw new ConflictException("REQUEST_ALREADY_DECIDED", "Заявка уже была отклонена или отменена");
        }
        var result = requests.accept(requestId, currentUserId);
        if (result.status() != RequestStatus.ACCEPTED) {
            throw new ConflictException("REQUEST_ALREADY_DECIDED", "Заявка уже была обработана другим решением");
        }
        return result;
    }

    public FriendRequest reject(UUID currentUserId, UUID requestId) {
        currentUsers.requireCurrentUser(currentUserId);
        var request = findRequest(requestId);
        requireRecipient(request, currentUserId);
        if (request.status() == RequestStatus.REJECTED) {
            return request;
        }
        if (request.status() != RequestStatus.PENDING) {
            throw new ConflictException("REQUEST_ALREADY_DECIDED", "Заявка уже была принята или отменена");
        }
        var result = requests.reject(requestId, currentUserId);
        if (result.status() != RequestStatus.REJECTED) {
            throw new ConflictException("REQUEST_ALREADY_DECIDED", "Заявка уже была обработана другим решением");
        }
        return result;
    }

    public FriendRequest cancel(UUID currentUserId, UUID requestId) {
        currentUsers.requireCurrentUser(currentUserId);
        var request = findRequest(requestId);
        if (!request.senderId().equals(currentUserId)) {
            throw new ForbiddenException("Отменить заявку может только её отправитель");
        }
        if (request.status() == RequestStatus.CANCELLED) {
            return request;
        }
        if (request.status() != RequestStatus.PENDING) {
            throw new ConflictException("REQUEST_ALREADY_DECIDED", "Нельзя отменить уже обработанную заявку");
        }
        var result = requests.cancel(requestId, currentUserId);
        if (result.status() != RequestStatus.CANCELLED) {
            throw new ConflictException("REQUEST_ALREADY_DECIDED", "Заявка уже была обработана другим решением");
        }
        return result;
    }

    private FriendRequest findRequest(UUID requestId) {
        return requests.findById(requestId)
                .orElseThrow(() -> new NotFoundException("REQUEST_NOT_FOUND", "Заявка не найдена"));
    }

    private static void requireRecipient(FriendRequest request, UUID currentUserId) {
        if (!request.recipientId().equals(currentUserId)) {
            throw new ForbiddenException("Изменить заявку может только её получатель");
        }
    }
}
