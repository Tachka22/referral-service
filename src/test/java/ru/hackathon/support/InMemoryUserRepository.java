package ru.hackathon.support;

import ru.hackathon.model.User;
import ru.hackathon.repository.LoginAlreadyExistsException;
import ru.hackathon.repository.ReferralCodeAlreadyExistsException;
import ru.hackathon.repository.UserRepository;

import java.util.HashMap;
<<<<<<< HEAD
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
=======
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
>>>>>>> origin/master

public class InMemoryUserRepository implements UserRepository {
    private final Map<UUID, User> usersById = new HashMap<>();

    @Override
    public Optional<User> findById(UUID id) {
        return Optional.ofNullable(usersById.get(id));
    }

    public Optional<User> findByLogin(String login) {
        return usersById.values().stream()
                .filter(user -> user.login().equals(login))
                .findFirst();
    }

    @Override
    public Optional<User> findByReferralCode(String referralCode) {
        return usersById.values().stream()
                .filter(user -> user.referralCode().equals(referralCode))
                .findFirst();
    }

    @Override
    public boolean existsByLogin(String login) {
        return findByLogin(login).isPresent();
    }

    @Override
    public boolean existsByReferralCode(String referralCode) {
        return findByReferralCode(referralCode).isPresent();
    }

    @Override
    public User create(User user) {
        if (existsByLogin(user.login())) {
            throw new LoginAlreadyExistsException();
        }
        if (existsByReferralCode(user.referralCode())) {
            throw new ReferralCodeAlreadyExistsException();
        }
        usersById.put(user.id(), user);
        return user;
    }

<<<<<<< HEAD
    @Override
    public List<User> findReferralsByInviterId(UUID inviterId) {
        return usersById.values().stream()
                .filter(user -> inviterId.equals(user.invitedById()))
                .collect(Collectors.toList());
    }

=======
>>>>>>> origin/master
    public void put(User user) {
        usersById.put(user.id(), user);
    }

    public int size() {
        return usersById.size();
    }
<<<<<<< HEAD
}
=======
}
>>>>>>> origin/master
