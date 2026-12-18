package ru.hackathon.service;

import org.junit.jupiter.api.Test;
import ru.hackathon.common.http.BadRequestException;
import ru.hackathon.common.http.ConflictException;
import ru.hackathon.model.User;
import ru.hackathon.repository.LoginAlreadyExistsException;
import ru.hackathon.support.InMemoryUserRepository;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegistrationServiceTest {
    private final InMemoryUserRepository users = new InMemoryUserRepository();
    private final RegistrationService service = new RegistrationService(users, new ReferralCodeGenerator());

    @Test
    void registersUserWithoutInvitation() {
        User created = service.register("user1");

        assertNotNull(created.id());
        assertEquals("user1", created.login());
        assertTrue(created.referralCode().matches("^[A-Z0-9]{8}$"));
        assertNull(created.invitedById());
        assertEquals(1, users.size());
        assertEquals(created, users.findById(created.id()).orElseThrow());
    }

    @Test
    void registersUserByReferralCodeAndStoresInviter() {
        User inviter = service.register("user1");

        User invited = service.registerByInvite("user2", inviter.referralCode());

        assertEquals(inviter.id(), invited.invitedById());
        assertNotNull(invited.referralCode());
        assertEquals(2, users.size());
        assertTrue(!inviter.referralCode().equals(invited.referralCode()));
    }

    @Test
    void rejectsUnknownReferralCodeWithoutCreatingUser() {
        service.register("user1");

        BadRequestException exception = assertThrows(
                BadRequestException.class, () -> service.registerByInvite("user2", "ZZZZ9999"));

        assertEquals("UNKNOWN_REFERRAL_CODE", exception.code());
        assertEquals(1, users.size());
        assertTrue(users.findByLogin("user2").isEmpty());
    }

    @Test
    void rejectsDuplicateLogin() {
        User inviter = service.register("user1");

        ConflictException exception = assertThrows(
                ConflictException.class, () -> service.registerByInvite("user1", inviter.referralCode()));

        assertEquals("LOGIN_ALREADY_EXISTS", exception.code());
        assertEquals(1, users.size());
    }

    @Test
    void retriesWhenGeneratedReferralCodeAlreadyExists() {
        users.put(new User(UUID.randomUUID(), "existing", "AAAAAAAA", null));

        var generator = new ReferralCodeGenerator() {
            private int call;

            @Override
            public String generate() {
                call++;
                return call == 1 ? "AAAAAAAA" : "BBBBBBBB";
            }
        };
        var serviceWithCollision = new RegistrationService(users, generator);

        User created = serviceWithCollision.register("new-user");

        assertEquals("BBBBBBBB", created.referralCode());
        assertEquals(2, users.size());
    }

    @Test
    void mapsConcurrentDuplicateLoginToConflict() {
        var racingUsers = new InMemoryUserRepository() {
            @Override
            public boolean existsByLogin(String login) {
                return false;
            }

            @Override
            public User create(User user) {
                throw new LoginAlreadyExistsException();
            }
        };
        var racingService = new RegistrationService(racingUsers, new ReferralCodeGenerator());

        ConflictException exception = assertThrows(ConflictException.class, () -> racingService.register("user1"));
        assertEquals("LOGIN_ALREADY_EXISTS", exception.code());
    }

    @Test
    void validatesBlankLoginAndReferralCode() {
        BadRequestException missingLogin = assertThrows(BadRequestException.class, () -> service.register("   "));
        assertEquals("LOGIN_REQUIRED", missingLogin.code());

        BadRequestException missingCode = assertThrows(
                BadRequestException.class, () -> service.registerByInvite("user2", " "));
        assertEquals("REFERRAL_CODE_REQUIRED", missingCode.code());
        assertEquals(0, users.size());
    }
}
