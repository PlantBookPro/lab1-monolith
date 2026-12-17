package com.plantarena.feed.application.usecase;

import com.plantarena.feed.application.gateway.OwnerDirectory;
import com.plantarena.feed.application.gateway.PlantCatalog;
import com.plantarena.feed.domain.FeedCard;
import com.plantarena.feed.application.gateway.FeedCardRepository;
import com.plantarena.shared.transaction.TransactionExecutor;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class FeedProjectionService implements ProjectWindowUseCase {

    private final FeedCardRepository cards;
    private final PlantCatalog plantCatalog;
    private final OwnerDirectory ownerDirectory;
    private final Clock clock;
    private final TransactionExecutor tx;

    public FeedProjectionService(FeedCardRepository cards, PlantCatalog plantCatalog,
                                 OwnerDirectory ownerDirectory, Clock clock) {
        this(cards, plantCatalog, ownerDirectory, clock, TransactionExecutor.direct());
    }

    public FeedProjectionService(FeedCardRepository cards, PlantCatalog plantCatalog,
                                 OwnerDirectory ownerDirectory, Clock clock,
                                 TransactionExecutor tx) {
        this.cards = cards;
        this.plantCatalog = plantCatalog;
        this.ownerDirectory = ownerDirectory;
        this.clock = clock;
        this.tx = tx;
    }

    @Override
    public void onWindowOpened(ProjectWindowUseCase.WindowCardsCommand command) {
        tx.run(() -> {
            Instant now = clock.instant();
            List<FeedCard> newCards = new ArrayList<>(command.cards().size());
            for (ProjectWindowUseCase.CardSeed seed : command.cards()) {
                PlantCatalog.PlantView plant = plantCatalog.findPlant(seed.plantId()).orElse(null);
                if (plant == null || !"ALIVE".equals(plant.lifeStatus())) {
                    log.warn("Карточка {} пропущена: растение {} отсутствует или не живое",
                        seed.entryId(), seed.plantId());
                    continue;
                }
                String displayName = ownerDirectory.findOwner(seed.userId())
                    .map(OwnerDirectory.OwnerView::displayName)
                    .orElse("Участник");
                newCards.add(new FeedCard(UUID.randomUUID(), command.windowId(),
                    command.tournamentId(), command.scope(), command.clusterId(), seed.entryId(),
                    seed.userId(), seed.plantId(), plant.assetId(), plant.title(), displayName,
                    seed.joinedAt(), command.closesAt(), now, 0L));
            }
            if (!newCards.isEmpty()) {
                cards.saveAll(newCards);
            }
        });
    }

    @Override
    public void onWindowClosed(UUID windowId) {
        tx.run(() -> cards.deleteAllByWindowId(windowId));
    }
}
