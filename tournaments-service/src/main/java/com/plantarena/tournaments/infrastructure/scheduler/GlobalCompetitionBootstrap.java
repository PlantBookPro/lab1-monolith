package com.plantarena.tournaments.infrastructure.scheduler;

import com.plantarena.tournaments.application.usecase.EnsureGlobalCompetitionUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;


@Component
@Slf4j
@RequiredArgsConstructor
public class GlobalCompetitionBootstrap implements ApplicationRunner {

    private final EnsureGlobalCompetitionUseCase ensureGlobalCompetition;

    @Override
    public void run(ApplicationArguments args) {
        ensureGlobalCompetition.ensure();
        log.info("Глобальный турнир гарантирован (id фиксирован, дубликатов нет)");
    }
}
