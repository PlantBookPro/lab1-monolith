package com.plantarena.tournaments.application.support;

import com.plantarena.tournaments.TournamentRepositoryContractTest;
import com.plantarena.tournaments.domain.InvitationStatus;
import com.plantarena.tournaments.application.gateway.TagRepository;
import com.plantarena.tournaments.application.gateway.TournamentRepository;
import java.util.UUID;

/** Фейк честен контракту TournamentRepository (раздел 14.2). */
class InMemoryTournamentRepositoryContractTest extends TournamentRepositoryContractTest {

    private final InMemoryTournamentRepository tournaments = new InMemoryTournamentRepository();
    private final InMemoryTagRepository tags = new InMemoryTagRepository(tournaments);

    @Override
    protected TournamentRepository repository() {
        return tournaments;
    }

    @Override
    protected TagRepository tags() {
        return tags;
    }

    @Override
    protected void givenInvitation(UUID tournamentId, UUID userId, InvitationStatus status) {
        tournaments.trackInvitation(tournamentId, userId, status);
    }

    @Override
    protected void givenEntry(UUID tournamentId, UUID userId) {
        tournaments.trackEntry(tournamentId, userId);
    }
}
