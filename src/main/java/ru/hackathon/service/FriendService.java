package ru.hackathon.service;

import com.google.inject.Inject;
import ru.hackathon.common.http.NotFoundException;
import ru.hackathon.dto.user.UserSummary;
import ru.hackathon.repository.FriendshipRepository;
import ru.hackathon.repository.UserRepository;

import java.util.List;
import java.util.UUID;

public class FriendService {

    private final FriendshipRepository friendshipRepository;
    private final UserRepository userRepository;

    @Inject
    public FriendService(FriendshipRepository friendshipRepository,
                         UserRepository userRepository) {
        this.friendshipRepository = friendshipRepository;
        this.userRepository = userRepository;
    }

    public List<UserSummary> getFriends(UUID userId) {
        userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден"));

        return friendshipRepository.findFriends(userId).stream()
                .map(u -> new UserSummary(u.id(), u.login()))
                .toList();
    }

    public void deleteFriend(UUID userId, UUID friendId) {
        userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден"));
        userRepository.findById(friendId)
                .orElseThrow(() -> new NotFoundException("FRIEND_NOT_FOUND", "Пользователь не найден"));

        friendshipRepository.deleteFriendship(userId, friendId);
    }
}
