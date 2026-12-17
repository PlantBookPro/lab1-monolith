package com.plantarena.identity.application.usecase;

import com.plantarena.identity.application.gateway.UserRepository;
import com.plantarena.identity.domain.User;
import com.plantarena.identity.domain.UserStatus;
import com.plantarena.shared.security.AppRole;
import com.plantarena.shared.security.CurrentActor;
import com.plantarena.shared.security.NotIdentifiedException;
import com.plantarena.shared.transaction.TransactionExecutor;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public class ResolveActorService implements ResolveActorUseCase {

    private final UserRepository users;
    private final TransactionExecutor tx;

    public ResolveActorService(UserRepository users) {
        this(users, TransactionExecutor.direct());
    }

    public ResolveActorService(UserRepository users, TransactionExecutor tx) {
        this.users = users;
        this.tx = tx;
    }

    @Override
    public CurrentActor resolve(UUID userId) {
        return tx.executeReadOnly(() -> {
            User user = users.findById(userId)
                .orElseThrow(() -> new NotIdentifiedException("Неизвестный пользователь: " + userId));
            if (user.status() != UserStatus.ACTIVE) {
                throw new NotIdentifiedException("Пользователь деактивирован: " + userId);
            }
            Set<AppRole> roles = user.roles().stream()
                .map(role -> AppRole.valueOf(role.name()))
                .collect(Collectors.toUnmodifiableSet());
            return CurrentActor.identified(user.id(), roles);
        });
    }
}
