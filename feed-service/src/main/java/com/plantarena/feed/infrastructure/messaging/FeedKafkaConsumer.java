package com.plantarena.feed.infrastructure.messaging;

import com.plantarena.feed.application.usecase.ProjectWindowUseCase;
import com.plantarena.shared.event.InboxStore;
import com.plantarena.shared.event.KafkaTopics;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
@Slf4j
public class FeedKafkaConsumer {

    private final InboxStore inboxStore;
    private final ProjectWindowUseCase projectWindow;
    private final TransactionTemplate transactionTemplate;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    @KafkaListener(topics = KafkaTopics.TOURNAMENT_LIFECYCLE_V1, groupId = "${spring.application.name}")
    public void onTournamentLifecycle(String message) {
        JsonNode root = objectMapper.readTree(message);
        String eventType = root.path("eventType").asString();
        if (!"VotingWindowOpened".equals(eventType) && !"VotingWindowClosed".equals(eventType)) {
            return;
        }
        UUID eventId = UUID.fromString(root.path("eventId").asString());
        JsonNode payload = root.path("payload");

        if ("VotingWindowOpened".equals(eventType)) {
            UUID windowId = UUID.fromString(payload.path("windowId").asString());
            UUID tournamentId = UUID.fromString(payload.path("tournamentId").asString());
            String scope = payload.path("scope").asString();
            JsonNode clusterNode = payload.path("clusterId");
            UUID clusterId = clusterNode.isMissingNode() || clusterNode.isNull()
                ? null : UUID.fromString(clusterNode.asString());
            Instant closesAt = Instant.parse(payload.path("closesAt").asString());
            List<ProjectWindowUseCase.CardSeed> cards = new ArrayList<>();
            for (JsonNode p : payload.path("participants")) {
                cards.add(new ProjectWindowUseCase.CardSeed(
                    UUID.fromString(p.path("entryId").asString()),
                    UUID.fromString(p.path("userId").asString()),
                    UUID.fromString(p.path("plantId").asString()),
                    Instant.parse(p.path("joinedAt").asString())));
            }
            var command = new ProjectWindowUseCase.WindowCardsCommand(
                windowId, tournamentId, scope, clusterId, closesAt, cards);

            transactionTemplate.executeWithoutResult(status -> {
                if (!inboxStore.tryMarkProcessed(eventId, eventType, clock.instant())) {
                    return;
                }
                projectWindow.onWindowOpened(command);
            });
        } else {
            UUID windowId = UUID.fromString(payload.path("windowId").asString());
            transactionTemplate.executeWithoutResult(status -> {
                if (!inboxStore.tryMarkProcessed(eventId, eventType, clock.instant())) {
                    return;
                }
                projectWindow.onWindowClosed(windowId);
            });
        }
    }
}
