package com.plantarena.tournaments.application.usecase;

import com.plantarena.tournaments.application.TagAlreadyExistsException;
import com.plantarena.tournaments.application.TagInUseException;
import com.plantarena.tournaments.application.TagNotFoundException;
import com.plantarena.tournaments.application.policy.TournamentsAccessPolicy;
import com.plantarena.shared.security.CurrentActor;
import com.plantarena.shared.transaction.TransactionExecutor;
import com.plantarena.tournaments.api.TagData;
import com.plantarena.tournaments.domain.Tag;
import com.plantarena.tournaments.application.gateway.TagRepository;
import com.plantarena.tournaments.application.gateway.TournamentRepository;
import java.time.Clock;
import java.util.List;
import java.util.UUID;

public class TagsService implements TagsUseCase {

    private final TagRepository tags;
    private final TournamentRepository tournaments;
    private final Clock clock;
    private final TransactionExecutor tx;

    public TagsService(TagRepository tags, TournamentRepository tournaments, Clock clock) {
        this(tags, tournaments, clock, TransactionExecutor.direct());
    }

    public TagsService(TagRepository tags, TournamentRepository tournaments, Clock clock,
                       TransactionExecutor tx) {
        this.tags = tags;
        this.tournaments = tournaments;
        this.clock = clock;
        this.tx = tx;
    }

    @Override
    public TagData create(CurrentActor actor, String name) {
        return tx.execute(() -> {
            TournamentsAccessPolicy.requireModeratorOrAdmin(actor);
            requireFreeName(name, null);
            return TournamentAssembler.toData(tags.save(Tag.create(name, clock.instant())));
        });
    }

    @Override
    public TagData rename(CurrentActor actor, UUID tagId, String name) {
        return tx.execute(() -> {
            TournamentsAccessPolicy.requireAdmin(actor);
            Tag tag = tags.findById(tagId)
                .orElseThrow(() -> new TagNotFoundException("Тег не найден: " + tagId));
            requireFreeName(name, tagId);
            tag.rename(name);
            return TournamentAssembler.toData(tags.save(tag));
        });
    }

    @Override
    public void delete(CurrentActor actor, UUID tagId) {
        tx.run(() -> {
            TournamentsAccessPolicy.requireAdmin(actor);
            Tag tag = tags.findById(tagId)
                .orElseThrow(() -> new TagNotFoundException("Тег не найден: " + tagId));
            if (tags.isUsedByTournament(tag.id())) {
                throw new TagInUseException("Тег используется турниром: " + tag.name());
            }
            tags.delete(tag.id());
        });
    }

    @Override
    public TagData get(CurrentActor actor, UUID tagId) {
        return tx.executeReadOnly(() -> {
            TournamentsAccessPolicy.requireIdentified(actor);
            return TournamentAssembler.toData(tags.findById(tagId)
                .orElseThrow(() -> new TagNotFoundException("Тег не найден: " + tagId)));
        });
    }

    @Override
    public TagListResult list(CurrentActor actor, int page, int size) {
        return tx.executeReadOnly(() -> {
            TournamentsAccessPolicy.requireIdentified(actor);
            int offset = page * size;
            List<TagData> items = tags.findAll(offset, size).stream()
                .map(TournamentAssembler::toData)
                .toList();
            return new TagListResult(items, tags.count());
        });
    }

    private void requireFreeName(String name, UUID exceptTagId) {
        tags.findByName(name == null ? "" : name.trim())
            .filter(tag -> !tag.id().equals(exceptTagId))
            .ifPresent(tag -> {
                throw new TagAlreadyExistsException("Тег с именем уже существует: " + tag.name());
            });
    }
}
