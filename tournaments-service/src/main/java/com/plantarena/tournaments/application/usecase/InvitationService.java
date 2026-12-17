package com.plantarena.tournaments.application.usecase;

import com.plantarena.tournaments.application.DuplicateInvitationException;
import com.plantarena.tournaments.application.InvitationNotFoundException;
import com.plantarena.tournaments.application.InvitedPlantNotFoundException;
import com.plantarena.tournaments.application.PlantReservationTransaction;
import com.plantarena.tournaments.application.RegistrationClosedException;
import com.plantarena.tournaments.application.TournamentNotFoundException;
import com.plantarena.tournaments.application.TournamentStateConflictException;
import com.plantarena.tournaments.application.UnknownUserException;
import com.plantarena.tournaments.application.policy.TournamentsAccessPolicy;
import com.plantarena.shared.event.IntegrationEventPublisher;
import com.plantarena.shared.security.CurrentActor;
import com.plantarena.shared.transaction.TransactionExecutor;
import com.plantarena.tournaments.api.InvitationData;
import com.plantarena.tournaments.api.event.InvitationCreatedEvent;
import com.plantarena.tournaments.application.gateway.ParticipantDirectoryGateway;
import com.plantarena.tournaments.application.gateway.PlantDirectoryGateway;
import com.plantarena.tournaments.application.gateway.PlantEligibilityGateway;
import com.plantarena.tournaments.domain.Invitation;
import com.plantarena.tournaments.application.gateway.InvitationRepository;
import com.plantarena.tournaments.domain.InvitationStatus;
import com.plantarena.tournaments.domain.Tournament;
import com.plantarena.tournaments.application.gateway.TournamentRepository;
import com.plantarena.tournaments.domain.TournamentStatus;
import java.time.Clock;
import java.util.List;
import java.util.UUID;

public class InvitationService implements InviteUserUseCase, RevokeInvitationUseCase,
        AcceptInvitationUseCase, DeclineInvitationUseCase, ListInvitationsUseCase {

    private final TournamentRepository tournaments;
    private final InvitationRepository invitations;
    private final PlantEligibilityGateway eligibility;
    private final PlantDirectoryGateway plantDirectory;
    private final ParticipantDirectoryGateway participants;
    private final IntegrationEventPublisher eventPublisher;
    private final Clock clock;
    private final TransactionExecutor tx;

    public InvitationService(TournamentRepository tournaments, InvitationRepository invitations,
                             PlantEligibilityGateway eligibility, PlantDirectoryGateway plantDirectory,
                             ParticipantDirectoryGateway participants,
                             IntegrationEventPublisher eventPublisher, Clock clock) {
        this(tournaments, invitations, eligibility, plantDirectory, participants, eventPublisher,
            clock, TransactionExecutor.direct());
    }

    public InvitationService(TournamentRepository tournaments, InvitationRepository invitations,
                             PlantEligibilityGateway eligibility, PlantDirectoryGateway plantDirectory,
                             ParticipantDirectoryGateway participants,
                             IntegrationEventPublisher eventPublisher, Clock clock,
                             TransactionExecutor tx) {
        this.tournaments = tournaments;
        this.invitations = invitations;
        this.eligibility = eligibility;
        this.plantDirectory = plantDirectory;
        this.participants = participants;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
        this.tx = tx;
    }

    @Override
    public InvitationData invite(CurrentActor actor, UUID tournamentId, UUID userId) {
        return tx.execute(() -> {
            TournamentsAccessPolicy.requireIdentified(actor);
            Tournament tournament = findTournament(tournamentId);
            TournamentsAccessPolicy.requireOrganizer(actor, tournament);
            if (!tournament.canInvite(clock.instant())) {
                throw new RegistrationClosedException(
                    "Приглашать можно в DRAFT/REGISTRATION_OPEN до дедлайна");
            }
            if (!participants.isKnownUser(userId)) {
                throw new UnknownUserException("Неизвестный пользователь: " + userId);
            }
            if (invitations.findByTournamentIdAndUserId(tournamentId, userId).isPresent()) {
                throw new DuplicateInvitationException(
                    "Пользователь уже приглашён в турнир: " + userId);
            }
            Invitation invitation = invitations.save(
                Invitation.invite(tournamentId, userId, actor.userId(), clock.instant()));
            publishInvitationCreated(invitation);
            return TournamentAssembler.toData(invitation);
        });
    }

    @Override
    public void revoke(CurrentActor actor, UUID tournamentId, UUID invitationId) {
        tx.run(() -> {
            TournamentsAccessPolicy.requireIdentified(actor);
            Tournament tournament = findTournament(tournamentId);
            TournamentsAccessPolicy.requireOrganizer(actor, tournament);
            if (!tournament.canInvite(clock.instant())) {
                throw new RegistrationClosedException("Отзывать приглашения можно до дедлайна");
            }
            Invitation invitation = findInvitation(invitationId);
            if (!invitation.tournamentId().equals(tournamentId)) {
                throw new InvitationNotFoundException("Приглашение не найдено: " + invitationId);
            }
            if (invitation.status() != InvitationStatus.INVITED) {
                throw new TournamentStateConflictException(
                    "Отзывать можно только не принятые приглашения, статус: " + invitation.status());
            }
            invitation.revoke(clock.instant());
            invitations.save(invitation);
        });
    }

    @Override
    public InvitationData accept(CurrentActor actor, UUID invitationId, UUID plantId) {
        return PlantReservationTransaction.execute(tx, eligibility,
            reservation -> acceptInTransaction(actor, invitationId, plantId, reservation));
    }

    private InvitationData acceptInTransaction(CurrentActor actor, UUID invitationId, UUID plantId,
                                               PlantReservationTransaction reservation) {
        TournamentsAccessPolicy.requireIdentified(actor);
        Invitation invitation = findInvitation(invitationId);
        TournamentsAccessPolicy.requireAddressee(actor, invitation);
        Tournament tournament = findTournament(invitation.tournamentId());
        if (!tournament.isAcceptingNow(clock.instant())) {
            throw new RegistrationClosedException(
                "Принимать приглашения можно только в REGISTRATION_OPEN до дедлайна");
        }
        if (invitation.status() == InvitationStatus.ACCEPTED_PENDING_MODERATION
                || invitation.status() == InvitationStatus.READY) {
            if (plantId != null && plantId.equals(invitation.submittedPlantId())) {
                return TournamentAssembler.toData(invitation);
            }
            throw new TournamentStateConflictException(
                "Приглашение уже принято; сначала откажитесь, затем подайте другое растение");
        }
        if (invitation.status() != InvitationStatus.INVITED) {
            throw new TournamentStateConflictException(
                "Приглашение уже закрыто: " + invitation.status());
        }
        PlantDirectoryGateway.PlantSnapshot plant = plantDirectory.findById(plantId)
            .orElseThrow(() -> new InvitedPlantNotFoundException("Растение не найдено: " + plantId));
        UUID submissionKey = UUID.randomUUID();
        UUID reservationId = reservation.reserve(actor.userId(), plantId, submissionKey);
        invitation.accept(plantId, reservationId, submissionKey, plant.approved(),
            clock.instant());
        return TournamentAssembler.toData(invitations.save(invitation));
    }

    @Override
    public InvitationData decline(CurrentActor actor, UUID invitationId) {
        return tx.execute(() -> {
            TournamentsAccessPolicy.requireIdentified(actor);
            Invitation invitation = findInvitation(invitationId);
            TournamentsAccessPolicy.requireAddressee(actor, invitation);
            Tournament tournament = findTournament(invitation.tournamentId());
            if (tournament.status() != TournamentStatus.DRAFT
                    && tournament.status() != TournamentStatus.REGISTRATION_OPEN) {
                throw new TournamentStateConflictException("Отказ возможен только до старта");
            }
            if (invitation.status() == InvitationStatus.DECLINED) {
                return TournamentAssembler.toData(invitation);
            }
            if (invitation.status() == InvitationStatus.REVOKED
                    || invitation.status() == InvitationStatus.EXPIRED) {
                throw new TournamentStateConflictException(
                    "Приглашение уже закрыто: " + invitation.status());
            }
            if (invitation.reservationId() != null) {
                eligibility.release(invitation.reservationId());
            }
            invitation.decline(clock.instant());
            return TournamentAssembler.toData(invitations.save(invitation));
        });
    }

    @Override
    public InvitationListResult list(CurrentActor actor, UUID tournamentId, int page, int size) {
        return tx.executeReadOnly(() -> {
            TournamentsAccessPolicy.requireIdentified(actor);
            Tournament tournament = findTournament(tournamentId);
            TournamentsAccessPolicy.requireOrganizer(actor, tournament);
            List<InvitationData> items = invitations
                .findByTournamentId(tournamentId, page * size, size).stream()
                .map(TournamentAssembler::toData)
                .toList();
            return new InvitationListResult(items, invitations.countByTournamentId(tournamentId));
        });
    }

    @Override
    public InvitationListResult listMine(CurrentActor actor, int page, int size) {
        return tx.executeReadOnly(() -> {
            TournamentsAccessPolicy.requireIdentified(actor);
            List<InvitationData> items =
                invitations.findByUserId(actor.userId(), page * size, size).stream()
                    .map(TournamentAssembler::toData)
                    .toList();
            return new InvitationListResult(items, invitations.countByUserId(actor.userId()));
        });
    }

    private void publishInvitationCreated(Invitation invitation) {
        UUID eventId = UUID.randomUUID();
        eventPublisher.publish(new InvitationCreatedEvent(eventId, InvitationCreatedEvent.TYPE,
            InvitationCreatedEvent.SCHEMA_VERSION, invitation.id(), invitation.version(),
            clock.instant(), eventId, new InvitationCreatedEvent.Payload(invitation.id(),
                invitation.tournamentId(), invitation.userId())));
    }

    private Tournament findTournament(UUID tournamentId) {
        return tournaments.findById(tournamentId)
            .orElseThrow(() -> new TournamentNotFoundException("Турнир не найден: " + tournamentId));
    }

    private Invitation findInvitation(UUID invitationId) {
        return invitations.findById(invitationId)
            .orElseThrow(() -> new InvitationNotFoundException(
                "Приглашение не найдено: " + invitationId));
    }
}
