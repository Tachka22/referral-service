package ru.hackathon.repository;

import ru.hackathon.model.User;

import java.util.List;
import java.util.UUID;

public interface FriendshipRepository {

    List<User> findFriends(UUID userId);

    boolean deleteFriendship(UUID userId, UUID friendId);

    boolean existsBetween(UUID userId, UUID otherUserId);
}