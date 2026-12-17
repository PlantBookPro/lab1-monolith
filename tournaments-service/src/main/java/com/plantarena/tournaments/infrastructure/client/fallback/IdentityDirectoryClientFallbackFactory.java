package com.plantarena.tournaments.infrastructure.client.fallback;

import com.plantarena.tournaments.infrastructure.client.IdentityDirectoryClient;
import org.springframework.stereotype.Component;

@Component
public class IdentityDirectoryClientFallbackFactory extends AbstractClientFallbackFactory<IdentityDirectoryClient> {

    public IdentityDirectoryClientFallbackFactory(IdentityDirectoryClientFallback fallback) {
        super(fallback);
    }
}
