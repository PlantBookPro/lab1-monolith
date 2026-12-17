package com.plantarena.identity.application.usecase;

import com.plantarena.identity.application.gateway.PasswordHasher;
import com.plantarena.identity.application.gateway.UserRepository;
import com.plantarena.identity.domain.Email;
import com.plantarena.identity.domain.User;
import com.plantarena.shared.transaction.TransactionExecutor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class BootstrapAdminService implements BootstrapAdminUseCase {

    private final UserRepository users;
    private final PasswordHasher passwordHasher;
    private final TransactionExecutor tx;

    public BootstrapAdminService(UserRepository users, PasswordHasher passwordHasher) {
        this(users, passwordHasher, TransactionExecutor.direct());
    }

    public BootstrapAdminService(UserRepository users, PasswordHasher passwordHasher, TransactionExecutor tx) {
        this.users = users;
        this.passwordHasher = passwordHasher;
        this.tx = tx;
    }

    @Override
    public void ensureAdmin(String email, String password, String displayName) {
        tx.run(() -> {
            Email adminEmail = new Email(email);
            if (users.findByEmail(adminEmail).isPresent()) {
                log.info("Bootstrap ADMIN уже существует, дубль не создаётся: {}", adminEmail.value());
                return;
            }
            users.save(User.bootstrapAdmin(adminEmail, displayName, passwordHasher.hash(password)));
            log.info("Создан bootstrap ADMIN: {}", adminEmail.value());
        });
    }
}
