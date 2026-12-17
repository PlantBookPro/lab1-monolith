package com.plantarena.tournaments.application;

import com.plantarena.shared.webflux.SpringTransactionExecutor;
import com.plantarena.tournaments.application.usecase.InvitationService;
import com.plantarena.tournaments.application.usecase.SubmitGlobalEntryService;
import com.plantarena.shared.event.IntegrationEventPublisher;
import com.plantarena.shared.security.AppRole;
import com.plantarena.shared.security.CurrentActor;
import com.plantarena.tournaments.application.gateway.ParticipantDirectoryGateway;
import com.plantarena.tournaments.application.gateway.ParticipantLocationsGateway;
import com.plantarena.tournaments.application.gateway.PlantDirectoryGateway;
import com.plantarena.tournaments.application.gateway.PlantEligibilityGateway;
import com.plantarena.tournaments.domain.Invitation;
import com.plantarena.tournaments.application.gateway.InvitationRepository;
import com.plantarena.tournaments.domain.Tournament;
import com.plantarena.tournaments.application.gateway.TournamentEntryRepository;
import com.plantarena.tournaments.application.gateway.TournamentRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionSystemException;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PlantReservationCompensationTest {

    enum Submission { GLOBAL, INVITATION }

    private final UUID userId = UUID.randomUUID();
    private final UUID plantId = UUID.randomUUID();
    private final UUID reservationId = UUID.randomUUID();
    private final CurrentActor actor = CurrentActor.identified(userId, Set.of(AppRole.USER));
    private final PlantEligibilityGateway eligibility = mock(PlantEligibilityGateway.class);
    private final PlantDirectoryGateway plants = mock(PlantDirectoryGateway.class);
    private final TournamentEntryRepository entries = mock(TournamentEntryRepository.class);
    private final InvitationRepository invitations = mock(InvitationRepository.class);
    private final RecordingTransactions manager = new RecordingTransactions();

    @BeforeEach
    void defaults() {
        when(eligibility.reserve(eq(userId), eq(plantId), any())).thenReturn(reservationId);
        when(plants.findById(plantId)).thenReturn(Optional.of(
            new PlantDirectoryGateway.PlantSnapshot(plantId, userId, true)));
        when(entries.save(any())).thenAnswer(call -> call.getArgument(0));
        when(invitations.save(any())).thenAnswer(call -> call.getArgument(0));
    }

    @ParameterizedTest
    @EnumSource(Submission.class)
    void saveFailureReleasesReservationAfterRollback(Submission submission) {
        var failure = new DataIntegrityViolationException("concurrent submission");
        when(entries.save(any())).thenThrow(failure);
        when(invitations.save(any())).thenThrow(failure);
        doAnswer(call -> {
            assertThat(manager.rolledBack).isTrue();
            return null;
        }).when(eligibility).release(reservationId);

        assertThatThrownBy(() -> submit(submission)).isSameAs(failure);
        verify(eligibility).release(reservationId);
    }

    @ParameterizedTest
    @EnumSource(Submission.class)
    void commitFailureAlsoReleasesReservation(Submission submission) {
        manager.failCommit = true;

        assertThatThrownBy(() -> submit(submission)).isInstanceOf(TransactionSystemException.class);
        assertThat(manager.rolledBack).isTrue();
        verify(eligibility).release(reservationId);
    }

    @ParameterizedTest
    @EnumSource(Submission.class)
    void committedSubmissionKeepsItsReservation(Submission submission) {
        submit(submission);

        assertThat(manager.committed).isTrue();
        verify(eligibility, never()).release(any());
    }

    @ParameterizedTest
    @EnumSource(Submission.class)
    void failedReserveDoesNotReleaseAnotherReservation(Submission submission) {
        var failure = new PlantNotReservableException("rejected by plants", null);
        when(eligibility.reserve(any(), any(), any())).thenThrow(failure);

        assertThatThrownBy(() -> submit(submission)).isSameAs(failure);
        verify(eligibility, never()).release(any());
    }

    @ParameterizedTest
    @EnumSource(Submission.class)
    void failedCompensationPreservesOriginalFailure(Submission submission) {
        var failure = new DataIntegrityViolationException("local save failed");
        var cleanupFailure = new IllegalStateException("plants unavailable");
        when(entries.save(any())).thenThrow(failure);
        when(invitations.save(any())).thenThrow(failure);
        doThrow(cleanupFailure).when(eligibility).release(reservationId);

        assertThatThrownBy(() -> submit(submission)).isSameAs(failure)
            .satisfies(error -> assertThat(error.getSuppressed()).containsExactly(cleanupFailure));
    }

    private void submit(Submission submission) {
        Clock clock = Clock.fixed(Instant.parse("2026-12-03T10:00:00Z"), ZoneOffset.UTC);
        var transactions = new SpringTransactionExecutor(manager);
        if (submission == Submission.GLOBAL) {
            var locations = mock(ParticipantLocationsGateway.class);
            when(locations.findLocation(userId)).thenReturn(Optional.of(
                new ParticipantLocationsGateway.UserLocation(55, 37, 1)));
            new SubmitGlobalEntryService(plants, locations, eligibility, entries,
                clock, transactions).submit(actor, plantId);
        } else {
            var tournament = Tournament.createDraft(UUID.randomUUID(), "Demo", null,
                clock.instant().plusSeconds(60), Duration.ofMinutes(1), 0.5, 2, Set.of(), clock.instant());
            tournament.openRegistration(clock.instant());
            var invitation = Invitation.invite(tournament.id(), userId, tournament.creatorId(), clock.instant());
            var tournaments = mock(TournamentRepository.class);
            when(tournaments.findById(tournament.id())).thenReturn(Optional.of(tournament));
            when(invitations.findById(invitation.id())).thenReturn(Optional.of(invitation));
            new InvitationService(tournaments, invitations, eligibility, plants,
                mock(ParticipantDirectoryGateway.class),
                mock(IntegrationEventPublisher.class), clock, transactions)
                .accept(actor, invitation.id(), plantId);
        }
    }

    private static final class RecordingTransactions extends AbstractPlatformTransactionManager {
        private boolean failCommit;
        private boolean rolledBack;
        private boolean committed;

        private RecordingTransactions() {
            setRollbackOnCommitFailure(true);
        }

        @Override
        protected Object doGetTransaction() { return new Object(); }

        @Override
        protected void doBegin(Object transaction, TransactionDefinition definition) { }

        @Override
        protected void doCommit(DefaultTransactionStatus status) {
            if (failCommit) {
                throw new TransactionSystemException("deferred constraint rejected commit");
            }
            committed = true;
        }

        @Override
        protected void doRollback(DefaultTransactionStatus status) { rolledBack = true; }
    }
}
