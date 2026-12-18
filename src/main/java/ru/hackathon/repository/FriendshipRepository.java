package ru.hackathon.repository;

import java.util.UUID;

public interface FriendshipRepository {
    boolean existsBetween(UUID firstUserId, UUID secondUserId);
}
