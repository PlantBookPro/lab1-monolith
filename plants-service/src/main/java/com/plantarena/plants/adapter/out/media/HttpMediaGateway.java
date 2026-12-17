package com.plantarena.plants.adapter.out.media;

import com.plantarena.plants.adapter.out.events.OutboxIntegrationEventPublisher;
import com.plantarena.plants.api.client.MediaDirectoryClient;
import com.plantarena.plants.application.AssetAlreadyClaimedException;
import com.plantarena.plants.application.port.out.MediaAssetClaimsGateway;
import com.plantarena.plants.application.port.out.MediaAssetsGateway;
import com.plantarena.shared.event.KafkaTopics;
import feign.FeignException;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Component
@RequiredArgsConstructor
public class HttpMediaGateway implements MediaAssetsGateway, MediaAssetClaimsGateway {

    private final MediaDirectoryClient mediaClient;
    private final OutboxIntegrationEventPublisher outboxPublisher;

    @Override
    public Optional<AssetMetadata> findById(UUID assetId) {
        try {
            MediaDirectoryClient.MediaAssetMetadataView view = mediaClient.getMetadata(assetId);
            return Optional.of(new AssetMetadata(view.id(), view.ownerId(),
                view.fingerprint(), view.fingerprintVersion()));
        } catch (FeignException.NotFound e) {
            return Optional.empty();
        }
    }

    @Override
    public void claim(UUID assetId, UUID plantId, boolean publiclyVisible) {
        if (publiclyVisible && TransactionSynchronizationManager.isActualTransactionActive()) {
            outboxPublisher.enqueueCommand(
                KafkaTopics.MEDIA_CLAIMS_V1,
                assetId,
                "MediaClaimPublicityUpdated",
                Map.of("assetId", assetId, "plantId", plantId, "publiclyVisible", true));
            return;
        }
        try {
            mediaClient.claim(assetId, new MediaDirectoryClient.ClaimRequest(plantId, publiclyVisible));
        } catch (FeignException.Conflict e) {
            throw new AssetAlreadyClaimedException("Файл уже задействован другим растением: " + assetId);
        }
    }

    @Override
    public void release(UUID assetId, UUID plantId) {
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            outboxPublisher.enqueueCommand(
                KafkaTopics.MEDIA_CLAIMS_V1,
                assetId,
                "MediaClaimReleased",
                Map.of("assetId", assetId, "plantId", plantId));
            return;
        }
        mediaClient.release(assetId, plantId);
    }
}
