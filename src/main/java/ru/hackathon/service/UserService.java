package ru.hackathon.service;

import com.google.inject.Inject;
import ru.hackathon.common.http.ForbiddenException;
import ru.hackathon.common.http.UnauthorizedException;
import ru.hackathon.model.User;
import ru.hackathon.repository.UserRepository;

import java.util.UUID;

public final class UserService {
    private final UserRepository users;

    @Inject
    public UserService(UserRepository users) { this.users = users; }

    public User requireCurrentUser(UUID currentUserId) {
        return users.findById(currentUserId)
                .orElseThrow(() -> new UnauthorizedException("Пользователь не существует"));
    }

    public User requireAccessToUser(UUID currentUserId, UUID requestedUserId) {
        User current = requireCurrentUser(currentUserId);
        if (!current.id().equals(requestedUserId)) {
            throw new ForbiddenException("Пользователь не может получить доступ к данным другого пользователя");
        }
        return current;
    }
}
