package com.plantarena.tournaments.application.usecase;

import java.time.Instant;


public interface CloseVotingWindowUseCase {

    
    int closeDue(Instant now, int limit);
}
