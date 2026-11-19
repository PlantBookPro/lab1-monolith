package com.plantarena.tournaments.api.client.fallback;

import com.plantarena.tournaments.api.client.ApiErrorDecoder;
import com.plantarena.tournaments.api.client.GeoClustersClient;
import feign.FeignException;
import org.springframework.stereotype.Component;
import reactivefeign.FallbackFactory;

@Component
public class GeoClustersClientFallbackFactory implements FallbackFactory<GeoClustersClient> {

    private final GeoClustersClient fallback;

    public GeoClustersClientFallbackFactory(GeoClustersClientFallback fallback) {
        this.fallback = fallback;
    }

    @Override
    public GeoClustersClient apply(Throwable cause) {
        if (ApiErrorDecoder.isBusinessError(cause)) {
            throw (FeignException) cause;
        }
        return fallback;
    }
}
