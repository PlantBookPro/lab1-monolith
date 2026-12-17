package com.plantarena.tournaments.application.usecase;

import com.plantarena.tournaments.application.ActiveGlobalEntryExistsException;
import com.plantarena.tournaments.application.GlobalCompetitionId;
import com.plantarena.tournaments.application.LocationRequiredException;
import com.plantarena.tournaments.application.PlantNotApprovedException;
import com.plantarena.tournaments.application.PlantReservationTransaction;
import com.plantarena.tournaments.application.SubmittedPlantNotFoundException;
import com.plantarena.tournaments.application.policy.TournamentsAccessPolicy;
import com.plantarena.shared.security.CurrentActor;
import com.plantarena.shared.transaction.TransactionExecutor;
import com.plantarena.tournaments.application.gateway.ParticipantLocationsGateway;
import com.plantarena.tournaments.application.gateway.PlantDirectoryGateway;
import com.plantarena.tournaments.application.gateway.PlantEligibilityGateway;
import com.plantarena.tournaments.domain.TournamentEntry;
import com.plantarena.tournaments.application.gateway.TournamentEntryRepository;
import java.time.Clock;
import java.util.UUID;

public class SubmitGlobalEntryService implements SubmitGlobalEntryUseCase {

    private final PlantDirectoryGateway plants;
    private final ParticipantLocationsGateway locations;
    private final PlantEligibilityGateway eligibility;
    private final TournamentEntryRepository entries;
    private final Clock clock;
    private final TransactionExecutor tx;

    public SubmitGlobalEntryService(PlantDirectoryGateway plants,
                                    ParticipantLocationsGateway locations,
                                    PlantEligibilityGateway eligibility,
                                    TournamentEntryRepository entries, Clock clock) {
        this(plants, locations, eligibility, entries, clock, TransactionExecutor.direct());
    }

    public SubmitGlobalEntryService(PlantDirectoryGateway plants,
                                    ParticipantLocationsGateway locations,
                                    PlantEligibilityGateway eligibility,
                                    TournamentEntryRepository entries, Clock clock,
                                    TransactionExecutor tx) {
        this.plants = plants;
        this.locations = locations;
        this.eligibility = eligibility;
        this.entries = entries;
        this.clock = clock;
        this.tx = tx;
    }

    @Override
    public GlobalEntryView submit(CurrentActor actor, UUID plantId) {
        TournamentsAccessPolicy.requireIdentified(actor);
        locations.findLocation(actor.userId())
            .orElseThrow(() -> new LocationRequiredException(
                "Для глобального участия нужны координаты в профиле (PUT /me/location)"));
        PlantDirectoryGateway.PlantSnapshot plant = plants.findById(plantId)
            .filter(snapshot -> snapshot.ownerId().equals(actor.userId()))
            .orElseThrow(() -> new SubmittedPlantNotFoundException(
                "Растение не найдено: " + plantId));
        if (!plant.approved()) {
            throw new PlantNotApprovedException(
                "Глобальный турнир принимает только одобренные модерацией растения (раздел 6)");
        }
        if (entries.findActiveGlobalByUserId(GlobalCompetitionId.VALUE, actor.userId())
            .isPresent()) {
            throw new ActiveGlobalEntryExistsException(
                "У пользователя уже есть активное глобальное участие (допущение 5)");
        }
        return PlantReservationTransaction.execute(tx, eligibility, reservation -> {
            UUID idempotencyKey = UUID.randomUUID();
            UUID reservationId = reservation.reserve(actor.userId(), plantId, idempotencyKey);
            TournamentEntry entry = TournamentEntry.queueForGlobal(GlobalCompetitionId.VALUE,
                actor.userId(), plantId, reservationId, clock.instant());
            entries.save(entry);
            return new GlobalEntryView(entry.id(), entry.plantId(), entry.status().name(),
                entry.joinedAt());
        });
    }
}
