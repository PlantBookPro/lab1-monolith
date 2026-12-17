package com.plantarena.identity.infrastructure.security;

import com.plantarena.identity.application.usecase.ResolveActorUseCase;
import com.plantarena.shared.security.CurrentActor;
import com.plantarena.shared.security.CurrentActorProvider;
import com.plantarena.shared.security.NotIdentifiedException;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class JwtCurrentActorProvider implements CurrentActorProvider {
    private final ResolveActorUseCase resolveActor;

    @Override
    public CurrentActor currentActor() {
        if (!(SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken jwt)) {
            return CurrentActor.guest();
        }
        UUID id;
        try {
            id = UUID.fromString(jwt.getName());
        } catch (IllegalArgumentException e) {
            throw new NotIdentifiedException("Недействительный токен доступа");
        }
        return resolveActor.resolve(id);
    }
}
