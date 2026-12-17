package com.plantarena.tournaments.infrastructure.security;

import com.plantarena.shared.security.AppRole;
import com.plantarena.shared.security.CurrentActor;
import com.plantarena.shared.security.NotIdentifiedException;
import com.plantarena.shared.webflux.Blocking;
import com.plantarena.shared.webflux.ReactiveCurrentActorProvider;
import com.plantarena.tournaments.infrastructure.client.IdentityDirectoryClient;
import feign.FeignException;
import com.plantarena.shared.security.JwtTokens;
import org.springframework.beans.factory.annotation.Value;
import java.util.EnumSet;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import reactor.util.context.ContextView;

@Component
@RequiredArgsConstructor
public class JwtReactiveCurrentActorProvider implements ReactiveCurrentActorProvider {

    private final IdentityDirectoryClient identityClient;

    private JwtTokens tokens;

    @Value("${JWT_SECRET:}")
    void configureTokens(String secret) {
        tokens = new JwtTokens(secret);
    }

    @Override
    public Mono<CurrentActor> currentActor() {
        return Mono.deferContextual(this::fromContext);
    }

    private Mono<CurrentActor> fromContext(ContextView contextView) {
        String header = contextView.getOrDefault(ActorContextWebFilter.AUTHORIZATION_CONTEXT_KEY, null);
        if (header == null) {
            return Mono.just(CurrentActor.guest());
        }
        UUID userId;
        try {
            userId = tokens.subject(header);
        } catch (NotIdentifiedException e) {
            return Mono.error(e);
        }
        return Blocking.call(() -> identityClient.getActor(userId))
            .map(view -> {
                EnumSet<AppRole> roles = EnumSet.noneOf(AppRole.class);
                view.roles().forEach(role -> roles.add(AppRole.valueOf(role)));
                return CurrentActor.identified(view.userId(), roles);
            })
            .onErrorMap(e -> e instanceof FeignException.NotFound || e instanceof FeignException.Unauthorized,
                e -> new NotIdentifiedException("Неизвестный или деактивированный пользователь: " + userId));
    }
}
