package com.plantarena.media.application.usecase;

import com.plantarena.media.api.AssetInUseException;
import com.plantarena.media.api.MediaAssetClaims;
import com.plantarena.media.application.gateway.AssetClaimRepository;
import com.plantarena.media.domain.AssetClaim;
import com.plantarena.shared.transaction.TransactionExecutor;
import java.time.Clock;
import java.util.UUID;

public class MediaAssetClaimsFacade implements MediaAssetClaims {

    private final AssetClaimRepository claims;
    private final Clock clock;
    private final TransactionExecutor tx;

    public MediaAssetClaimsFacade(AssetClaimRepository claims, Clock clock) {
        this(claims, clock, TransactionExecutor.direct());
    }

    public MediaAssetClaimsFacade(AssetClaimRepository claims, Clock clock, TransactionExecutor tx) {
        this.claims = claims;
        this.clock = clock;
        this.tx = tx;
    }

    @Override
    public void claim(UUID assetId, UUID plantId, boolean publiclyVisible) {
        tx.run(() -> {
            claims.findByAssetId(assetId).ifPresent(existing -> {
                if (!existing.plantId().equals(plantId)) {
                    throw new AssetInUseException(
                        "Файл уже задействован растением: " + existing.plantId());
                }
            });
            claims.save(AssetClaim.claimed(assetId, plantId, publiclyVisible, clock.instant()));
        });
    }

    @Override
    public void release(UUID assetId, UUID plantId) {
        tx.run(() -> claims.findByAssetId(assetId)
            .filter(claim -> claim.plantId().equals(plantId))
            .ifPresent(claim -> claims.deleteByAssetId(assetId)));
    }
}
