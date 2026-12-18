package ru.hackathon.repository;

import ru.hackathon.model.User;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository {

    Optional<User> findById(UUID id);

    Optional<User> findByReferralCode(String referralCode);

    List<User> findReferralsByInviterId(UUID inviterId);

    boolean existsByLogin(String login);

    boolean existsByReferralCode(String referralCode);

    /**
     * Inserts a new user in a transaction.
     *
     * @throws LoginAlreadyExistsException       if the login is already taken
     * @throws ReferralCodeAlreadyExistsException if the referral code is already taken
     */
    User create(User user);
}