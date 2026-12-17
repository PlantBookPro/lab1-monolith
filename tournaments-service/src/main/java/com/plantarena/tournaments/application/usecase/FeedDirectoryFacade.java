package com.plantarena.tournaments.application.usecase;

import com.plantarena.shared.transaction.TransactionExecutor;
import com.plantarena.tournaments.api.FeedDirectory;
import com.plantarena.tournaments.application.gateway.TournamentEntryRepository;
import com.plantarena.tournaments.application.gateway.VotingWindowRepository;
import java.util.Set;
import java.util.UUID;

public class FeedDirectoryFacade implements FeedDirectory {

    private final VotingWindowRepository windows;
    private final TournamentEntryRepository entries;
    private final TransactionExecutor tx;

    public FeedDirectoryFacade(VotingWindowRepository windows,
                               TournamentEntryRepository entries) {
        this(windows, entries, TransactionExecutor.direct());
    }

    public FeedDirectoryFacade(VotingWindowRepository windows,
                               TournamentEntryRepository entries,
                               TransactionExecutor tx) {
        this.windows = windows;
        this.entries = entries;
        this.tx = tx;
    }

    @Override
    public Set<UUID> findVotedEntryIdsInOpenWindows(String subjectKey) {
        return tx.executeReadOnly(() -> windows.findVotedEntryIdsInOpenWindows(subjectKey));
    }

    @Override
    public Set<UUID> findParticipatedTournamentIds(UUID userId) {
        return tx.executeReadOnly(() -> entries.findTournamentIdsByUserId(userId));
    }
}
