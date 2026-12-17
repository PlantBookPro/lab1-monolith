package com.plantarena.tournaments.application.support;

import com.plantarena.tournaments.GuestSessionRepositoryContractTest;
import com.plantarena.tournaments.application.gateway.GuestSessionRepository;

/** In-memory-наследник контракта GuestSessionRepository. */
class InMemoryGuestSessionRepositoryContractTest extends GuestSessionRepositoryContractTest {

    private final InMemoryGuestSessionRepository repository = new InMemoryGuestSessionRepository();

    @Override
    protected GuestSessionRepository repository() {
        return repository;
    }
}
