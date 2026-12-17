package com.plantarena.tournaments.presentation.web;

import com.plantarena.shared.webflux.Blocking;
import com.plantarena.shared.webflux.ReactiveCurrentActorProvider;
import com.plantarena.tournaments.application.policy.TournamentsAccessPolicy;
import com.plantarena.tournaments.application.usecase.AdvanceGlobalCompetitionUseCase;
import com.plantarena.tournaments.application.usecase.CloseVotingWindowUseCase;
import com.plantarena.tournaments.application.usecase.StartTournamentUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Clock;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;


@RestController
@RequestMapping("/api/v1/internal/demo/jobs")
@Profile({"dev", "test"})
@Tag(name = "demo")
@RequiredArgsConstructor
public class DemoJobsController {

    private final StartTournamentUseCase startTournament;
    private final CloseVotingWindowUseCase closeVotingWindow;
    private final AdvanceGlobalCompetitionUseCase advanceGlobalCompetition;
    private final ReactiveCurrentActorProvider actors;
    private final Clock clock;

    @PostMapping("/run-due")
    @Operation(operationId = "demo-run-due-jobs",
        summary = "Обработать наступившие дедлайны турниров и окон (dev/test, M/A)")
    public Mono<Map<String, Integer>> runDue() {
        return actors.currentActor().flatMap(actor -> Blocking.call(() -> {
                TournamentsAccessPolicy.requireModeratorOrAdmin(actor);
                AdvanceGlobalCompetitionUseCase.AdvanceReport report =
                    advanceGlobalCompetition.advance(clock.instant());
                return Map.of(
                    "processed", startTournament.startDue(clock.instant(), 10),
                    "closedWindows", closeVotingWindow.closeDue(clock.instant(), 10),
                    "globalQualificationClosed", report.qualificationClosed(),
                    "globalFinalClosed", report.finalClosed(),
                    "globalFinalsOpened", report.finalsOpened(),
                    "globalEpochsOpened", report.epochsOpened());
            }));
    }
}
