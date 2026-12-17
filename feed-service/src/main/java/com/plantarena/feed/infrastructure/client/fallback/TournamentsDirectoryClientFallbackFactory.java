package com.plantarena.feed.infrastructure.client.fallback;

import com.plantarena.feed.infrastructure.client.ApiErrorDecoder;
import com.plantarena.feed.infrastructure.client.TournamentsDirectoryClient;
import feign.FeignException;
import org.springframework.stereotype.Component;
import reactivefeign.FallbackFactory;

@Component
public class TournamentsDirectoryClientFallbackFactory implements FallbackFactory<TournamentsDirectoryClient> {

    private final TournamentsDirectoryClient fallback;

    public TournamentsDirectoryClientFallbackFactory(TournamentsDirectoryClientFallback fallback) {
        this.fallback = fallback;
    }

    @Override
    public TournamentsDirectoryClient apply(Throwable cause) {
        if (cause instanceof FeignException.NotFound || ApiErrorDecoder.isBusinessError(cause)) {
            throw (FeignException) cause;
        }
        return fallback;
    }
}
