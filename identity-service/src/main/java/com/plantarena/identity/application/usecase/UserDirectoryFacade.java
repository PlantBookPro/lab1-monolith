package com.plantarena.identity.application.usecase;

import com.plantarena.identity.api.UserDirectory;
import com.plantarena.identity.application.gateway.UserRepository;
import com.plantarena.identity.domain.UserStatus;
import com.plantarena.shared.transaction.TransactionExecutor;
import java.util.Optional;
import java.util.UUID;

public class UserDirectoryFacade implements UserDirectory {

    private final UserRepository users;
    private final TransactionExecutor tx;

    public UserDirectoryFacade(UserRepository users) {
        this(users, TransactionExecutor.direct());
    }

    public UserDirectoryFacade(UserRepository users, TransactionExecutor tx) {
        this.users = users;
        this.tx = tx;
    }

    @Override
    public Optional<UserData> findById(UUID userId) {
        return tx.executeReadOnly(() -> users.findById(userId)
            .map(user -> new UserData(user.id(), user.displayName(),
                user.status() == UserStatus.ACTIVE)));
    }

    @Override
    public Optional<UserLocation> findLocation(UUID userId) {
        return tx.executeReadOnly(() -> users.findById(userId)
            .flatMap(user -> Optional.ofNullable(user.location())
                .map(location -> new UserLocation(location.latitude(), location.longitude(),
                    user.version()))));
    }
}
