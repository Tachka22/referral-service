package ru.hackathon.controller;

import com.google.inject.Inject;
import io.javalin.http.Context;
import ru.hackathon.common.http.BadRequestException;
import ru.hackathon.dto.user.RegisterRequest;
import ru.hackathon.dto.user.RegisterResponse;
import ru.hackathon.model.User;
import ru.hackathon.service.RegistrationService;

public final class RegistrationController {
    private static final String REFERRAL_QUERY_PARAM = "ref";

    private final RegistrationService registrations;

    @Inject
    public RegistrationController(RegistrationService registrations) {
        this.registrations = registrations;
    }

    public void register(Context ctx) {
        var request = parseBody(ctx);
        ctx.status(200).json(toResponse(registrations.register(request.login())));
    }

    public void registerByInvite(Context ctx) {
        var request = parseBody(ctx);
        var queryCode = ctx.queryParam(REFERRAL_QUERY_PARAM);
        var referralCode = queryCode != null && !queryCode.isBlank()
                ? queryCode
                : request.referralCode();
        ctx.status(200).json(toResponse(registrations.registerByInvite(request.login(), referralCode)));
    }

    private static RegisterRequest parseBody(Context ctx) {
        var body = ctx.body();
        if (body == null || body.isBlank()) {
            throw new BadRequestException("INVALID_REQUEST", "Тело запроса не должно быть пустым");
        }
        try {
            var request = ctx.bodyAsClass(RegisterRequest.class);
            if (request == null) {
                throw new BadRequestException("INVALID_REQUEST", "Некорректный JSON");
            }
            return request;
        } catch (BadRequestException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new BadRequestException("INVALID_REQUEST", "Некорректный JSON");
        }
    }

    private static RegisterResponse toResponse(User user) {
        return new RegisterResponse(user.id(), user.referralCode(), user.invitedById());
    }
}
