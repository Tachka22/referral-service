package ru.hackathon.repository;

import ru.hackathon.model.User;

<<<<<<< HEAD
import java.util.List;
=======
>>>>>>> origin/master
import java.util.Optional;
import java.util.UUID;

public interface UserRepository {
<<<<<<< HEAD

=======
>>>>>>> origin/master
    Optional<User> findById(UUID id);

    Optional<User> findByReferralCode(String referralCode);

<<<<<<< HEAD
    List<User> findReferralsByInviterId(UUID inviterId);

=======
>>>>>>> origin/master
    boolean existsByLogin(String login);

    boolean existsByReferralCode(String referralCode);

<<<<<<< HEAD
    User create(User user);
}
=======
    /**
     * Inserts a new user in a transaction.
     *
     * @throws LoginAlreadyExistsException       if the login is already taken
     * @throws ReferralCodeAlreadyExistsException if the referral code is already taken
     */
    User create(User user);
}
>>>>>>> origin/master
