package com.plantarena.feed.infrastructure.client;

import com.plantarena.feed.infrastructure.client.fallback.PlantsDirectoryClientFallbackFactory;
import java.util.UUID;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "plants-service", fallbackFactory = PlantsDirectoryClientFallbackFactory.class)
public interface PlantsDirectoryClient {

    @GetMapping("/internal/plants/{plantId}")
    PlantView getPlant(@PathVariable("plantId") UUID plantId);

    record PlantView(UUID id, UUID ownerId, UUID assetId, String title,
                     String moderationStatus, String lifeStatus) {}
}
