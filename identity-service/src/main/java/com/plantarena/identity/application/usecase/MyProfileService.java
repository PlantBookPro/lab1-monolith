package com.plantarena.identity.application.usecase;

import com.plantarena.identity.application.UserNotFoundException;
import com.plantarena.identity.application.UserResult;
import com.plantarena.identity.application.gateway.UserRepository;
import com.plantarena.identity.application.policy.IdentityAccessPolicy;
import com.plantarena.identity.domain.GeoPoint;
import com.plantarena.identity.domain.User;
import com.plantarena.shared.security.CurrentActor;
import com.plantarena.shared.transaction.TransactionExecutor;
import java.util.UUID;

public class MyProfileService implements MyProfileUseCase {

    private final UserRepository users;
    private final TransactionExecutor tx;

    public MyProfileService(UserRepository users) {
        this(users, TransactionExecutor.direct());
    }

    public MyProfileService(UserRepository users, TransactionExecutor tx) {
        this.users = users;
        this.tx = tx;
    }

    @Override
    public UserResult me(CurrentActor actor) {
        IdentityAccessPolicy.requireIdentified(actor);
        return tx.executeReadOnly(() -> UserResult.from(findUser(actor.userId())));
    }

    @Override
    public UserResult updateLocation(CurrentActor actor, double latitude, double longitude) {
        IdentityAccessPolicy.requireIdentified(actor);
        return tx.execute(() -> {
            User user = findUser(actor.userId());
            user.moveTo(new GeoPoint(latitude, longitude));
            return UserResult.from(users.save(user));
        });
    }

    private User findUser(UUID userId) {
        return users.findById(userId)
            .orElseThrow(() -> new UserNotFoundException(userId));
    }
}
