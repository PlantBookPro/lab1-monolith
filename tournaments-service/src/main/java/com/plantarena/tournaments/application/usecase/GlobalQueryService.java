package com.plantarena.tournaments.application.usecase;

import com.plantarena.tournaments.application.ClusterNotFoundException;
import com.plantarena.tournaments.application.GlobalCompetitionId;
import com.plantarena.tournaments.application.GlobalCompetitionSettings;
import com.plantarena.tournaments.application.policy.TournamentsAccessPolicy;
import com.plantarena.shared.security.CurrentActor;
import com.plantarena.shared.web.PaginationParams;
import com.plantarena.tournaments.application.usecase.SubmitGlobalEntryUseCase.GlobalEntryView;
import com.plantarena.tournaments.domain.ParticipantRanking;
import com.plantarena.tournaments.application.gateway.QualificationEpochRepository;
import com.plantarena.tournaments.application.gateway.TournamentEntryRepository;
import com.plantarena.tournaments.domain.VotingWindow;
import com.plantarena.tournaments.application.gateway.VotingWindowRepository;
import com.plantarena.shared.transaction.TransactionExecutor;
import com.plantarena.tournaments.domain.WindowParticipant;
import com.plantarena.tournaments.domain.WindowScope;
import java.time.Clock;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class GlobalQueryService implements GetGlobalInfoUseCase, ListGlobalClustersUseCase,
        GetGlobalLeaderboardUseCase, GetMyGlobalEntryUseCase {

    private final VotingWindowRepository windows;
    private final QualificationEpochRepository epochs;
    private final TournamentEntryRepository entries;
    private final GlobalCompetitionSettings settings;
    private final Clock clock;
    private final TransactionExecutor tx;

    public GlobalQueryService(VotingWindowRepository windows, QualificationEpochRepository epochs,
                              TournamentEntryRepository entries, GlobalCompetitionSettings settings,
                              Clock clock) {
        this(windows, epochs, entries, settings, clock, TransactionExecutor.direct());
    }

    public GlobalQueryService(VotingWindowRepository windows, QualificationEpochRepository epochs,
                              TournamentEntryRepository entries, GlobalCompetitionSettings settings,
                              Clock clock, TransactionExecutor tx) {
        this.windows = windows;
        this.epochs = epochs;
        this.entries = entries;
        this.settings = settings;
        this.clock = clock;
        this.tx = tx;
    }

    @Override
    public GlobalInfo globalInfo() {
        return tx.executeReadOnly(() -> {
            EpochInfo epoch = epochs.findOpenByTournamentId(GlobalCompetitionId.VALUE)
                .map(found -> new EpochInfo(found.id(), found.sequence(), found.opensAt(),
                    found.closesAt()))
                .orElse(null);
            WindowInfo finalWindow = currentFinal()
                .map(window -> new WindowInfo(window.id(), window.sequence(), window.opensAt(),
                    window.closesAt()))
                .orElse(null);
            return new GlobalInfo(settings.epochDuration().toSeconds(),
                settings.finalWindowDuration().toSeconds(), epoch, finalWindow);
        });
    }

    @Override
    public ClusterListResult list(PaginationParams page) {
        return tx.executeReadOnly(() -> {
            List<GlobalCluster> clusters = epochs
                .findOpenByTournamentId(GlobalCompetitionId.VALUE)
                .stream()
                .flatMap(epoch -> windows.findOpenByEpochId(epoch.id()).stream())
                .map(window -> new GlobalCluster(window.clusterId(), window.clusterKey(),
                    window.id(), window.participants().size(), window.closesAt()))
                .sorted(Comparator.comparing(GlobalCluster::clusterKey)
                    .thenComparing(GlobalCluster::clusterId))
                .toList();
            List<GlobalCluster> pageItems = clusters.stream()
                .skip(page.offset()).limit(page.size()).toList();
            return new ClusterListResult(pageItems, clusters.size());
        });
    }

    @Override
    public GlobalLeaderboard finalLeaderboard(PaginationParams page) {
        return tx.executeReadOnly(() -> {
            Optional<VotingWindow> window = currentFinal();
            if (window.isEmpty()) {
                return new GlobalLeaderboard("FINAL", null, null, clock.instant(), List.of());
            }
            return leaderboard("FINAL", window.orElseThrow(), page);
        });
    }

    @Override
    public GlobalLeaderboard clusterLeaderboard(UUID clusterId, PaginationParams page) {
        return tx.executeReadOnly(() -> {
            VotingWindow window = windows.findOpenByClusterId(clusterId)
                .orElseThrow(() -> new ClusterNotFoundException("Кластер не найден: " + clusterId));
            return leaderboard("QUALIFICATION", window, page);
        });
    }

    @Override
    public Optional<GlobalEntryView> findActive(CurrentActor actor) {
        return tx.executeReadOnly(() -> {
            TournamentsAccessPolicy.requireIdentified(actor);
            return entries.findActiveGlobalByUserId(GlobalCompetitionId.VALUE, actor.userId())
                .map(entry -> new GlobalEntryView(entry.id(), entry.plantId(),
                    entry.status().name(), entry.joinedAt()));
        });
    }

    private GlobalLeaderboard leaderboard(String scope, VotingWindow window,
                                           PaginationParams page) {
        List<WindowParticipant> ranked = ParticipantRanking.rank(window.participants());
        List<Item> items = ranked.stream()
            .skip(page.offset()).limit(page.size())
            .map(participant -> new Item(participant.entryId(), participant.userId(),
                participant.score()))
            .toList();
        return new GlobalLeaderboard(scope, window.id(), window.closesAt(), clock.instant(),
            items);
    }

    private Optional<VotingWindow> currentFinal() {
        return windows.findOpenByScope(GlobalCompetitionId.VALUE, WindowScope.FINAL)
            .or(() -> windows.findLatestByTournamentIdAndScope(GlobalCompetitionId.VALUE,
                WindowScope.FINAL));
    }
}
