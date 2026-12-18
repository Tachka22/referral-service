package ru.hackathon.service;

import com.google.inject.Inject;
import ru.hackathon.common.http.ForbiddenException;
<<<<<<< HEAD
import ru.hackathon.common.http.NotFoundException;
import ru.hackathon.dto.user.InviterResponse;
import ru.hackathon.dto.user.ReferralCodeResponse;
import ru.hackathon.dto.user.ReferralsResponse;
import ru.hackathon.model.User;
import ru.hackathon.repository.UserRepository;

import java.util.List;
import java.util.UUID;

public class UserService {

    private final UserRepository userRepository;

    @Inject
    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User requireCurrentUser(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден"));
    }

    public User requireAccessToUser(UUID currentUserId, UUID requestedId) {
        if (!currentUserId.equals(requestedId)) {
            throw new ForbiddenException("Нет доступа к другому пользователю");
        }
        return userRepository.findById(requestedId)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден"));
    }

    public ReferralCodeResponse getReferralCode(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден"));
        return new ReferralCodeResponse(user.referralCode());
    }

    public InviterResponse getInviter(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден"));
        return new InviterResponse(user.invitedById());
    }

    public ReferralsResponse getReferrals(UUID userId) {
        userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден"));

        List<User> invited = userRepository.findReferralsByInviterId(userId);
        List<ReferralsResponse.Item> items = invited.stream()
                .map(u -> new ReferralsResponse.Item(u.id(), u.login()))
                .toList();
        return new ReferralsResponse(items, items.size());
    }
}
=======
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
>>>>>>> origin/master
