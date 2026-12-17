package com.plantarena.identity.application.usecase;

import com.plantarena.identity.application.EmailAlreadyInUseException;
import com.plantarena.identity.application.UserNotFoundException;
import com.plantarena.identity.application.UserResult;
import com.plantarena.identity.application.gateway.PasswordHasher;
import com.plantarena.identity.application.gateway.UserRepository;
import com.plantarena.identity.application.policy.IdentityAccessPolicy;
import com.plantarena.identity.domain.Email;
import com.plantarena.identity.domain.User;
import com.plantarena.shared.security.CurrentActor;
import com.plantarena.shared.transaction.TransactionExecutor;
import java.util.List;
import java.util.UUID;

public class UserAdministrationService implements UserAdministrationUseCase {

    private final UserRepository users;
    private final PasswordHasher passwordHasher;
    private final TransactionExecutor tx;

    public UserAdministrationService(UserRepository users, PasswordHasher passwordHasher) {
        this(users, passwordHasher, TransactionExecutor.direct());
    }

    public UserAdministrationService(UserRepository users, PasswordHasher passwordHasher, TransactionExecutor tx) {
        this.users = users;
        this.passwordHasher = passwordHasher;
        this.tx = tx;
    }

    @Override
    public UserResult create(CurrentActor actor, CreateUserCommand command) {
        IdentityAccessPolicy.requireAdmin(actor);
        return tx.execute(() -> {
            Email email = new Email(command.email());
            if (users.findByEmail(email).isPresent()) {
                throw new EmailAlreadyInUseException(email);
            }
            User user = User.registerUser(email, command.displayName(),
                passwordHasher.hash(command.password()));
            return UserResult.from(users.save(user));
        });
    }

    @Override
    public UserResult get(CurrentActor actor, UUID userId) {
        IdentityAccessPolicy.requireViewUser(actor, userId);
        return tx.executeReadOnly(() -> UserResult.from(findUser(userId)));
    }

    @Override
    public UserListResult list(CurrentActor actor, int page, int size) {
        IdentityAccessPolicy.requireUserManagement(actor);
        return tx.executeReadOnly(() -> {
            List<UserResult> items = users.findAll(page * size, size).stream()
                .map(UserResult::from)
                .toList();
            return new UserListResult(items, users.count());
        });
    }

    @Override
    public UserResult updateDisplayName(CurrentActor actor, UUID userId, String displayName) {
        IdentityAccessPolicy.requireEditProfile(actor, userId);
        return tx.execute(() -> {
            User user = findUser(userId);
            user.changeDisplayName(displayName);
            return UserResult.from(users.save(user));
        });
    }

    @Override
    public void deactivate(CurrentActor actor, UUID userId) {
        IdentityAccessPolicy.requireAdmin(actor);
        tx.run(() -> {
            User user = findUser(userId);
            user.deactivate();
            users.save(user);
        });
    }

    @Override
    public UserResult grantModerator(CurrentActor actor, UUID userId) {
        IdentityAccessPolicy.requireAdmin(actor);
        return tx.execute(() -> {
            User user = findUser(userId);
            user.grantModerator();
            return UserResult.from(users.save(user));
        });
    }

    @Override
    public UserResult revokeModerator(CurrentActor actor, UUID userId) {
        IdentityAccessPolicy.requireAdmin(actor);
        return tx.execute(() -> {
            User user = findUser(userId);
            user.revokeModerator();
            return UserResult.from(users.save(user));
        });
    }

    private User findUser(UUID userId) {
        return users.findById(userId)
            .orElseThrow(() -> new UserNotFoundException(userId));
    }
}
