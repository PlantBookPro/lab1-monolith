package com.plantarena.feed.infrastructure.client.fallback;

import com.plantarena.feed.infrastructure.client.PlantsDirectoryClient;
import org.springframework.stereotype.Component;

@Component
public class PlantsDirectoryClientFallbackFactory extends AbstractClientFallbackFactory<PlantsDirectoryClient> {

    public PlantsDirectoryClientFallbackFactory(PlantsDirectoryClientFallback fallback) {
        super(fallback);
    }
}
