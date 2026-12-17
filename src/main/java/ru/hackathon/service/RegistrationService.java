package ru.hackathon.service;

import com.google.inject.Inject;
import ru.hackathon.common.http.BadRequestException;
import ru.hackathon.common.http.ConflictException;
import ru.hackathon.model.User;
import ru.hackathon.repository.LoginAlreadyExistsException;
import ru.hackathon.repository.ReferralCodeAlreadyExistsException;
import ru.hackathon.repository.UserRepository;

import java.util.UUID;

public final class RegistrationService {
    private static final int MAX_CODE_GENERATION_ATTEMPTS = 100;

    private final UserRepository users;
    private final ReferralCodeGenerator codeGenerator;

    @Inject
    public RegistrationService(UserRepository users, ReferralCodeGenerator codeGenerator) {
        this.users = users;
        this.codeGenerator = codeGenerator;
    }

    public User register(String login) {
        var normalizedLogin = requireLogin(login);
        requireLoginIsFree(normalizedLogin);
        return createWithUniqueReferralCode(normalizedLogin, null);
    }

    public User registerByInvite(String login, String referralCode) {
        var normalizedLogin = requireLogin(login);
        requireLoginIsFree(normalizedLogin);
        var inviter = users.findByReferralCode(requireReferralCode(referralCode))
                .orElseThrow(() -> new BadRequestException(
                        "UNKNOWN_REFERRAL_CODE", "Реферальный код не найден"));
        return createWithUniqueReferralCode(normalizedLogin, inviter.id());
    }

    private User createWithUniqueReferralCode(String login, UUID invitedById) {
        for (int attempt = 0; attempt < MAX_CODE_GENERATION_ATTEMPTS; attempt++) {
            var referralCode = codeGenerator.generate();
            if (users.existsByReferralCode(referralCode)) {
                continue;
            }
            try {
                return users.create(new User(UUID.randomUUID(), login, referralCode, invitedById));
            } catch (ReferralCodeAlreadyExistsException exception) {
                // The code was generated concurrently: try another one.
            } catch (LoginAlreadyExistsException exception) {
                throw loginConflict();
            }
        }
        throw new IllegalStateException("Не удалось сгенерировать уникальный реферальный код");
    }

    private void requireLoginIsFree(String login) {
        if (users.existsByLogin(login)) {
            throw loginConflict();
        }
    }

    private static ConflictException loginConflict() {
        return new ConflictException("LOGIN_ALREADY_EXISTS", "Логин уже занят");
    }

    private static String requireLogin(String login) {
        if (login == null || login.isBlank()) {
            throw new BadRequestException("LOGIN_REQUIRED", "Логин не указан");
        }
        return login.trim();
    }

    private static String requireReferralCode(String referralCode) {
        if (referralCode == null || referralCode.isBlank()) {
            throw new BadRequestException("REFERRAL_CODE_REQUIRED", "Реферальный код не указан");
        }
        return referralCode.trim();
    }
}
