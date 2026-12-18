package ru.hackathon.config;

import com.google.inject.AbstractModule;
import com.google.inject.Provides;
import com.google.inject.Singleton;
import org.postgresql.ds.PGSimpleDataSource;
<<<<<<< HEAD
import ru.hackathon.common.http.CurrentUserResolver;
import ru.hackathon.controller.FriendController;
import ru.hackathon.controller.FriendRequestController;
import ru.hackathon.controller.RegistrationController;
import ru.hackathon.controller.UserController;
=======
>>>>>>> origin/master
import ru.hackathon.repository.FriendRequestRepository;
import ru.hackathon.repository.FriendshipRepository;
import ru.hackathon.repository.UserRepository;
import ru.hackathon.repository.jdbc.JdbcFriendRequestRepository;
import ru.hackathon.repository.jdbc.JdbcFriendshipRepository;
import ru.hackathon.repository.jdbc.JdbcUserRepository;
<<<<<<< HEAD
import ru.hackathon.service.FriendRequestService;
import ru.hackathon.service.FriendService;
import ru.hackathon.service.ReferralCodeGenerator;
=======
import ru.hackathon.common.http.CurrentUserResolver;
import ru.hackathon.controller.FriendRequestController;
import ru.hackathon.controller.RegistrationController;
import ru.hackathon.controller.UserController;
import ru.hackathon.service.ReferralCodeGenerator;
import ru.hackathon.service.FriendRequestService;
>>>>>>> origin/master
import ru.hackathon.service.RegistrationService;
import ru.hackathon.service.UserService;

import javax.sql.DataSource;

public final class AppModule extends AbstractModule {
<<<<<<< HEAD

=======
>>>>>>> origin/master
    @Override
    protected void configure() {
        bind(UserRepository.class).to(JdbcUserRepository.class).in(Singleton.class);
        bind(FriendRequestRepository.class).to(JdbcFriendRequestRepository.class).in(Singleton.class);
        bind(FriendshipRepository.class).to(JdbcFriendshipRepository.class).in(Singleton.class);
<<<<<<< HEAD

        bind(ReferralCodeGenerator.class).in(Singleton.class);
        bind(UserService.class).in(Singleton.class);
        bind(FriendService.class).in(Singleton.class);
        bind(FriendRequestService.class).in(Singleton.class);
        bind(RegistrationService.class).in(Singleton.class);

        bind(UserController.class).in(Singleton.class);
        bind(FriendController.class).in(Singleton.class);
        bind(FriendRequestController.class).in(Singleton.class);
        bind(RegistrationController.class).in(Singleton.class);

=======
        bind(ReferralCodeGenerator.class).in(Singleton.class);
        bind(UserService.class).in(Singleton.class);
        bind(FriendRequestService.class).in(Singleton.class);
        bind(RegistrationService.class).in(Singleton.class);
        bind(UserController.class).in(Singleton.class);
        bind(FriendRequestController.class).in(Singleton.class);
        bind(RegistrationController.class).in(Singleton.class);
>>>>>>> origin/master
        bind(CurrentUserResolver.class).in(Singleton.class);
        bind(Routes.class).in(Singleton.class);
    }

    @Provides
    @Singleton
    DataSource dataSource() {
        var dataSource = new PGSimpleDataSource();
        dataSource.setUrl(env("DB_URL", "jdbc:postgresql://localhost:5432/referral"));
        dataSource.setUser(env("DB_USER", "referral"));
        dataSource.setPassword(env("DB_PASSWORD", "referral"));
        return dataSource;
    }

    private static String env(String name, String fallback) {
        var value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }
<<<<<<< HEAD
}
=======
}
>>>>>>> origin/master
