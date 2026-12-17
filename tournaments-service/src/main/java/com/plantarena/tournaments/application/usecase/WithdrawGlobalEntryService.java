package com.plantarena.tournaments.application.usecase;

import com.plantarena.tournaments.application.GlobalEntryNotFoundException;
import com.plantarena.tournaments.application.GlobalEntryNotWithdrawableException;
import com.plantarena.tournaments.application.policy.TournamentsAccessPolicy;
import com.plantarena.shared.security.CurrentActor;
import com.plantarena.shared.transaction.TransactionExecutor;
import com.plantarena.tournaments.application.gateway.PlantEligibilityGateway;
import com.plantarena.tournaments.domain.EntryStatus;
import com.plantarena.tournaments.domain.TournamentEntry;
import com.plantarena.tournaments.application.gateway.TournamentEntryRepository;
import java.util.UUID;

public class WithdrawGlobalEntryService implements WithdrawGlobalEntryUseCase {

    private final TournamentEntryRepository entries;
    private final PlantEligibilityGateway eligibility;
    private final TransactionExecutor tx;

    public WithdrawGlobalEntryService(TournamentEntryRepository entries,
                                      PlantEligibilityGateway eligibility) {
        this(entries, eligibility, TransactionExecutor.direct());
    }

    public WithdrawGlobalEntryService(TournamentEntryRepository entries,
                                      PlantEligibilityGateway eligibility,
                                      TransactionExecutor tx) {
        this.entries = entries;
        this.eligibility = eligibility;
        this.tx = tx;
    }

    @Override
    public void withdraw(CurrentActor actor, UUID entryId) {
        TournamentsAccessPolicy.requireIdentified(actor);
        tx.run(() -> {
            TournamentEntry entry = entries.findById(entryId)
                .filter(found -> found.userId().equals(actor.userId()))
                .orElseThrow(() -> new GlobalEntryNotFoundException(
                    "Участие не найдено: " + entryId));
            if (entry.status() != EntryStatus.QUEUED) {
                throw new GlobalEntryNotWithdrawableException(
                    "Снять можно только заявку из очереди (QUEUED), текущий статус: "
                        + entry.status());
            }
            entry.withdraw();
            entries.save(entry);
            eligibility.release(entry.reservationId());
        });
    }
}
