package com.plantarena.plants.application.usecase;

import com.plantarena.plants.application.AssetAlreadyClaimedException;
import com.plantarena.plants.application.AssetNotFoundException;
import com.plantarena.plants.application.ImageRestrictedException;
import com.plantarena.plants.application.PlantUnderReservationException;
import com.plantarena.plants.application.policy.PlantsAccessPolicy;
import com.plantarena.plants.api.PlantData;
import com.plantarena.plants.api.PlantLifeStatus;
import com.plantarena.plants.api.PlantModerationStatus;
import com.plantarena.plants.api.PlantNotFoundException;
import com.plantarena.plants.api.event.PlantSubmittedEvent;
import com.plantarena.plants.application.gateway.MediaAssetClaimsGateway;
import com.plantarena.plants.application.gateway.MediaAssetsGateway;
import com.plantarena.plants.domain.ImageFingerprint;
import com.plantarena.plants.domain.ImageRestriction;
import com.plantarena.plants.application.gateway.ImageRestrictionRepository;
import com.plantarena.plants.domain.ImageReusePolicy;
import com.plantarena.plants.domain.ModerationStatus;
import com.plantarena.plants.domain.Plant;
import com.plantarena.plants.application.gateway.PlantRepository;
import com.plantarena.plants.application.gateway.PlantReservationRepository;
import com.plantarena.shared.event.IntegrationEventPublisher;
import com.plantarena.shared.security.AppRole;
import com.plantarena.shared.security.CurrentActor;
import com.plantarena.shared.transaction.TransactionExecutor;
import java.time.Clock;
import java.util.List;
import java.util.UUID;

public class PlantService implements SubmitPlantUseCase, ListPlantsUseCase, GetPlantUseCase,
        RenamePlantUseCase, ArchivePlantUseCase, GetPlantModerationUseCase {

    private final PlantRepository plants;
    private final ImageRestrictionRepository restrictions;
    private final PlantReservationRepository reservations;
    private final MediaAssetsGateway mediaAssets;
    private final MediaAssetClaimsGateway mediaClaims;
    private final IntegrationEventPublisher eventPublisher;
    private final ImageReusePolicy reusePolicy = new ImageReusePolicy();
    private final Clock clock;
    private final TransactionExecutor tx;

    public PlantService(PlantRepository plants, ImageRestrictionRepository restrictions,
                        PlantReservationRepository reservations, MediaAssetsGateway mediaAssets,
                        MediaAssetClaimsGateway mediaClaims, IntegrationEventPublisher eventPublisher,
                        Clock clock) {
        this(plants, restrictions, reservations, mediaAssets, mediaClaims, eventPublisher, clock,
            TransactionExecutor.direct());
    }

    public PlantService(PlantRepository plants, ImageRestrictionRepository restrictions,
                        PlantReservationRepository reservations, MediaAssetsGateway mediaAssets,
                        MediaAssetClaimsGateway mediaClaims, IntegrationEventPublisher eventPublisher,
                        Clock clock, TransactionExecutor tx) {
        this.plants = plants;
        this.restrictions = restrictions;
        this.reservations = reservations;
        this.mediaAssets = mediaAssets;
        this.mediaClaims = mediaClaims;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
        this.tx = tx;
    }

    @Override
    public PlantData submit(CurrentActor actor, SubmitPlantCommand command) {
        return tx.execute(() -> {
            PlantsAccessPolicy.requireIdentified(actor);
            MediaAssetsGateway.AssetMetadata asset = mediaAssets.findById(command.assetId())
                .orElseThrow(() -> new AssetNotFoundException("Файл не найден: " + command.assetId()));
            if (!asset.ownerId().equals(actor.userId())) {
                throw new AssetNotFoundException("Файл не найден");
            }
            plants.findActiveByAssetId(asset.id()).ifPresent(existing -> {
                throw new AssetAlreadyClaimedException(
                    "Файл уже задействован растением: " + existing.id());
            });
            ImageFingerprint fingerprint =
                new ImageFingerprint(asset.fingerprint(), asset.fingerprintVersion());
            requireNotRestricted(actor.userId(), fingerprint);

            Plant plant = Plant.submit(actor.userId(), asset.id(), fingerprint,
                command.title(), clock.instant());
            plants.save(plant);
            mediaClaims.claim(asset.id(), plant.id(), false);

            UUID eventId = UUID.randomUUID();
            eventPublisher.publish(new PlantSubmittedEvent(eventId, PlantSubmittedEvent.TYPE,
                PlantSubmittedEvent.SCHEMA_VERSION, plant.id(), plant.version(), clock.instant(),
                eventId,
                new PlantSubmittedEvent.Payload(plant.id(), plant.ownerId(), plant.assetId(),
                    plant.fingerprint().value(), plant.fingerprint().algorithmVersion())));
            return toData(plant);
        });
    }

    @Override
    public PlantListResult list(CurrentActor actor, UUID ownerId, int page, int size) {
        return tx.executeReadOnly(() -> {
            PlantsAccessPolicy.requireIdentified(actor);
            UUID targetOwner = ownerId == null ? actor.userId() : ownerId;
            boolean ownView = targetOwner.equals(actor.userId()) || actor.hasRole(AppRole.ADMIN);
            List<Plant> items = ownView
                ? plants.findByOwner(targetOwner, page * size, size)
                : plants.findApprovedByOwner(targetOwner, page * size, size);
            long total = ownView
                ? plants.countByOwner(targetOwner)
                : plants.countApprovedByOwner(targetOwner);
            return new PlantListResult(items.stream().map(PlantService::toData).toList(), total);
        });
    }

    @Override
    public PlantData get(CurrentActor actor, UUID plantId) {
        return tx.executeReadOnly(() -> {
            Plant plant = loadVisible(plantId);
            PlantsAccessPolicy.requirePlantViewer(actor, plant);
            return toData(plant);
        });
    }

    @Override
    public PlantData rename(CurrentActor actor, UUID plantId, String title) {
        return tx.execute(() -> {
            Plant plant = loadVisible(plantId);
            PlantsAccessPolicy.requirePlantViewer(actor, plant);
            PlantsAccessPolicy.requirePlantOwner(actor, plant);
            plant.rename(title);
            return toData(plants.save(plant));
        });
    }

    @Override
    public void archive(CurrentActor actor, UUID plantId) {
        tx.run(() -> {
            Plant plant = loadVisible(plantId);
            PlantsAccessPolicy.requirePlantViewer(actor, plant);
            PlantsAccessPolicy.requirePlantOwner(actor, plant);
            if (reservations.findActiveByPlantId(plant.id()).isPresent()) {
                throw new PlantUnderReservationException(
                    "Растение под активным резервом изображения: " + plant.id());
            }
            plant.archive(clock.instant());
            plants.save(plant);
            mediaClaims.release(plant.assetId(), plant.id());
        });
    }

    @Override
    public ModerationStatusResult moderation(CurrentActor actor, UUID plantId) {
        return tx.executeReadOnly(() -> {
            Plant plant = loadVisible(plantId);
            PlantsAccessPolicy.requireModerationViewer(actor, plant);
            return new ModerationStatusResult(
                PlantModerationStatus.valueOf(plant.moderationStatus().name()),
                plant.moderationReason(),
                plant.moderationStatus() == ModerationStatus.REJECTED);
        });
    }

    private void requireNotRestricted(UUID ownerId, ImageFingerprint fingerprint) {
        List<ImageRestriction> history =
            restrictions.findByOwnerAndFingerprint(ownerId, fingerprint.value());
        reusePolicy.activeRestriction(history, clock.instant())
            .ifPresent(restriction -> {
                throw new ImageRestrictedException(restriction);
            });
    }

    
    private Plant loadVisible(UUID plantId) {
        Plant plant = plants.findById(plantId)
            .orElseThrow(() -> new PlantNotFoundException("Растение не найдено: " + plantId));
        if (plant.archivedAt() != null) {
            throw new PlantNotFoundException("Растение не найдено: " + plantId);
        }
        return plant;
    }

    private static PlantData toData(Plant plant) {
        return new PlantData(plant.id(), plant.ownerId(), plant.assetId(), plant.title(),
            PlantModerationStatus.valueOf(plant.moderationStatus().name()),
            PlantLifeStatus.valueOf(plant.lifeStatus().name()),
            plant.createdAt(), plant.diedAt(), plant.archivedAt());
    }
}
