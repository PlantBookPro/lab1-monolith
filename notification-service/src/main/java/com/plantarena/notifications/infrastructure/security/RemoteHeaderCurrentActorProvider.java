package com.plantarena.notifications.infrastructure.security;

import com.plantarena.notifications.infrastructure.client.IdentityDirectoryClient;
import com.plantarena.shared.security.AppRole;
import com.plantarena.shared.security.CurrentActor;
import com.plantarena.shared.security.CurrentActorProvider;
import com.plantarena.shared.security.JwtTokens;
import com.plantarena.shared.security.NotIdentifiedException;
import feign.FeignException;
import java.util.EnumSet;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Component
@RequiredArgsConstructor
public class RemoteHeaderCurrentActorProvider implements CurrentActorProvider {

    private final IdentityDirectoryClient identityClient;
    private JwtTokens tokens;

    @Value("${JWT_SECRET:}")
    void configureTokens(String secret) {
        tokens = new JwtTokens(secret);
    }

    @Override
    public CurrentActor currentActor() {
        ServletRequestAttributes attributes =
            (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            throw new NotIdentifiedException("Нет текущего HTTP-запроса: идентификация невозможна");
        }
        String header = attributes.getRequest().getHeader("Authorization");
        if (header == null) {
            return CurrentActor.guest();
        }
        UUID userId = tokens.subject(header);
        try {
            IdentityDirectoryClient.ActorView view = identityClient.getActor(userId);
            EnumSet<AppRole> roles = EnumSet.noneOf(AppRole.class);
            view.roles().forEach(role -> roles.add(AppRole.valueOf(role)));
            return CurrentActor.identified(view.userId(), roles);
        } catch (FeignException.NotFound | FeignException.Unauthorized e) {
            throw new NotIdentifiedException("Неизвестный или деактивированный пользователь: " + userId);
        }
    }
}
