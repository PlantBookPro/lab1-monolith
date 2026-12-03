package com.plantarena.identity.application;

import com.plantarena.identity.domain.Email;
import com.plantarena.identity.domain.PasswordHasher;
import com.plantarena.identity.domain.UserRepository;
import com.plantarena.identity.domain.UserStatus;
import com.plantarena.shared.security.NotIdentifiedException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthenticateUserService {
    private final UserRepository users;
    private final PasswordHasher passwords;

    @Transactional(readOnly = true)
    public UUID authenticate(String email, String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw invalidCredentials();
        }
        Email address;
        try {
            address = new Email(email);
        } catch (IllegalArgumentException ex) {
            throw invalidCredentials();
        }
        return users.findByEmail(address)
            .filter(user -> user.status() == UserStatus.ACTIVE)
            .filter(user -> passwords.matches(password, user.passwordHash()))
            .orElseThrow(AuthenticateUserService::invalidCredentials)
            .id();
    }

    private static NotIdentifiedException invalidCredentials() {
        return new NotIdentifiedException("Неверный email или пароль");
    }
}
