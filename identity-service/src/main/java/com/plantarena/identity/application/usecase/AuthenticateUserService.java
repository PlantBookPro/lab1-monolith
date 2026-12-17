package com.plantarena.identity.application.usecase;

import com.plantarena.identity.application.gateway.PasswordHasher;
import com.plantarena.identity.application.gateway.UserRepository;
import com.plantarena.identity.domain.Email;
import com.plantarena.identity.domain.UserStatus;
import com.plantarena.shared.security.NotIdentifiedException;
import com.plantarena.shared.transaction.TransactionExecutor;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

public class AuthenticateUserService {
    private final UserRepository users;
    private final PasswordHasher passwords;
    private final TransactionExecutor tx;

    public AuthenticateUserService(UserRepository users, PasswordHasher passwords) {
        this(users, passwords, TransactionExecutor.direct());
    }

    public AuthenticateUserService(UserRepository users, PasswordHasher passwords, TransactionExecutor tx) {
        this.users = users;
        this.passwords = passwords;
        this.tx = tx;
    }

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
        return tx.executeReadOnly(() -> users.findByEmail(address)
            .filter(user -> user.status() == UserStatus.ACTIVE)
            .filter(user -> passwords.matches(password, user.passwordHash()))
            .orElseThrow(AuthenticateUserService::invalidCredentials)
            .id());
    }

    private static NotIdentifiedException invalidCredentials() {
        return new NotIdentifiedException("Неверный email или пароль");
    }
}
