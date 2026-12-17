package com.plantarena.feed.infrastructure.client.fallback;

import com.plantarena.feed.infrastructure.client.IdentityDirectoryClient;
import org.springframework.stereotype.Component;

@Component
public class IdentityDirectoryClientFallbackFactory extends AbstractClientFallbackFactory<IdentityDirectoryClient> {

    public IdentityDirectoryClientFallbackFactory(IdentityDirectoryClientFallback fallback) {
        super(fallback);
    }
}
