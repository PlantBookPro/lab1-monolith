package com.plantarena.feed.infrastructure.tournaments;

import com.plantarena.feed.infrastructure.client.TournamentsDirectoryClient;
import com.plantarena.feed.application.gateway.VotingDirectory;
import java.util.stream.Collectors;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class HttpVotingDirectory implements VotingDirectory {

    private final TournamentsDirectoryClient tournamentsClient;

    @Override
    public Set<UUID> findVotedEntryIdsInOpenWindows(String subjectKey) {
        return tournamentsClient.votedEntryIds(subjectKey)
                .collect(Collectors.toSet())
            .block();
    }

    @Override
    public Set<UUID> findParticipatedTournamentIds(UUID userId) {
        return tournamentsClient.participatedTournamentIds(userId)
                .collect(Collectors.toSet())
            .block();
    }
}
