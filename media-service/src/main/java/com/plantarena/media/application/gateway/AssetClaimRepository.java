package com.plantarena.media.application.gateway;

import com.plantarena.media.domain.AssetClaim;
import java.util.Optional;
import java.util.UUID;


public interface AssetClaimRepository {

    Optional<AssetClaim> findByAssetId(UUID assetId);

    AssetClaim save(AssetClaim claim);

    void deleteByAssetId(UUID assetId);
}
