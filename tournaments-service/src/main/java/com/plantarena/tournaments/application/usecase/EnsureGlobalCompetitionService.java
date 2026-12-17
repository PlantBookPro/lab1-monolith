package com.plantarena.tournaments.application.usecase;

import com.plantarena.shared.transaction.TransactionExecutor;
import com.plantarena.tournaments.application.GlobalCompetitionId;
import com.plantarena.tournaments.domain.Tournament;
import com.plantarena.tournaments.application.gateway.TournamentRepository;
import java.time.Clock;

public class EnsureGlobalCompetitionService implements EnsureGlobalCompetitionUseCase {

    private final TournamentRepository tournaments;
    private final Clock clock;
    private final TransactionExecutor tx;

    public EnsureGlobalCompetitionService(TournamentRepository tournaments, Clock clock) {
        this(tournaments, clock, TransactionExecutor.direct());
    }

    public EnsureGlobalCompetitionService(TournamentRepository tournaments, Clock clock,
                                          TransactionExecutor tx) {
        this.tournaments = tournaments;
        this.clock = clock;
        this.tx = tx;
    }

    @Override
    public void ensure() {
        tx.run(() -> {
            if (tournaments.findById(GlobalCompetitionId.VALUE).isPresent()) {
                return;
            }
            tournaments.save(Tournament.global(GlobalCompetitionId.VALUE, GlobalCompetitionId.VALUE,
                clock.instant()));
        });
    }
}
