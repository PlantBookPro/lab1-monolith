package com.plantarena.tournaments.application.usecase;

import com.plantarena.tournaments.application.TournamentNotFoundException;
import com.plantarena.tournaments.application.UnknownStatusFilterException;
import com.plantarena.tournaments.application.policy.TournamentsAccessPolicy;
import com.plantarena.shared.security.CurrentActor;
import com.plantarena.shared.transaction.TransactionExecutor;
import com.plantarena.tournaments.api.EntryData;
import com.plantarena.tournaments.api.TournamentData;
import com.plantarena.tournaments.domain.Invitation;
import com.plantarena.tournaments.application.gateway.InvitationRepository;
import com.plantarena.tournaments.domain.InvitationStatus;
import com.plantarena.tournaments.domain.Tournament;
import com.plantarena.tournaments.application.gateway.TournamentEntryRepository;
import com.plantarena.tournaments.application.gateway.TournamentRepository;
import com.plantarena.tournaments.domain.TournamentStatus;
import com.plantarena.tournaments.domain.TournamentType;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class TournamentQueryService implements ListTournamentsUseCase, GetTournamentUseCase,
        ListEntriesUseCase {

    private static final Set<InvitationStatus> ACTIVE_INVITATION_STATUSES = Set.of(
        InvitationStatus.INVITED, InvitationStatus.ACCEPTED_PENDING_MODERATION,
        InvitationStatus.READY);

    private final TournamentRepository tournaments;
    private final InvitationRepository invitations;
    private final TournamentEntryRepository entries;
    private final TransactionExecutor tx;

    public TournamentQueryService(TournamentRepository tournaments,
                                  InvitationRepository invitations,
                                  TournamentEntryRepository entries) {
        this(tournaments, invitations, entries, TransactionExecutor.direct());
    }

    public TournamentQueryService(TournamentRepository tournaments,
                                  InvitationRepository invitations,
                                  TournamentEntryRepository entries,
                                  TransactionExecutor tx) {
        this.tournaments = tournaments;
        this.invitations = invitations;
        this.entries = entries;
        this.tx = tx;
    }

    @Override
    public TournamentListResult list(CurrentActor actor, String status, UUID tagId,
                                     int page, int size) {
        return tx.executeReadOnly(() -> {
            TournamentsAccessPolicy.requireIdentified(actor);
            TournamentRepository.TournamentFilter filter =
                new TournamentRepository.TournamentFilter(actor.userId(), actor.hasRole(
                    com.plantarena.shared.security.AppRole.ADMIN), parseStatus(status), tagId,
                    page * size, size);
            List<TournamentData> items = tournaments.search(filter).stream()
                .map(TournamentAssembler::toData)
                .toList();
            return new TournamentListResult(items, tournaments.count(filter));
        });
    }


    private TournamentStatus parseStatus(String status) {
        if (status == null) {
            return null;
        }
        try {
            return TournamentStatus.valueOf(status);
        } catch (IllegalArgumentException e) {
            throw new UnknownStatusFilterException(
                "Неизвестный статус турнира: " + status
                    + " (допустимо: DRAFT, REGISTRATION_OPEN, RUNNING, FINISHED, CANCELLED)");
        }
    }

    @Override
    public TournamentData get(CurrentActor actor, UUID tournamentId) {
        return tx.executeReadOnly(() -> {
            Tournament tournament = find(tournamentId);
            if (tournament.type() == TournamentType.GLOBAL) {
                throw new TournamentNotFoundException("Турнир не найден: " + tournamentId);
            }
            TournamentsAccessPolicy.requireTournamentViewer(actor, tournament,
                visibleBeyondOrganizer(actor, tournamentId));
            return TournamentAssembler.toData(tournament);
        });
    }

    @Override
    public EntryListResult list(CurrentActor actor, UUID tournamentId, int page, int size) {
        return tx.executeReadOnly(() -> {
            Tournament tournament = find(tournamentId);
            TournamentsAccessPolicy.requireTournamentViewer(actor, tournament,
                visibleBeyondOrganizer(actor, tournamentId));
            List<EntryData> items = entries.findByTournamentId(tournamentId, page * size, size)
                .stream()
                .map(TournamentAssembler::toData)
                .toList();
            return new EntryListResult(items, entries.countByTournamentId(tournamentId));
        });
    }

    private boolean visibleBeyondOrganizer(CurrentActor actor, UUID tournamentId) {
        boolean invited = invitations.findByTournamentIdAndUserId(tournamentId, actor.userId())
            .map(invitation -> ACTIVE_INVITATION_STATUSES.contains(invitation.status()))
            .orElse(false);
        return invited || entries.existsByTournamentIdAndUserId(tournamentId, actor.userId());
    }

    private Tournament find(UUID tournamentId) {
        return tournaments.findById(tournamentId)
            .orElseThrow(() -> new TournamentNotFoundException("Турнир не найден: " + tournamentId));
    }
}
