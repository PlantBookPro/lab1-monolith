package com.plantarena.media.infrastructure.messaging;

import com.plantarena.media.api.MediaAssetClaims;
import com.plantarena.shared.event.InboxStore;
import com.plantarena.shared.event.KafkaTopics;
import java.time.Clock;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
public class MediaKafkaConsumer {

    private final InboxStore inboxStore;
    private final MediaAssetClaims mediaAssetClaims;
    private final TransactionTemplate transactionTemplate;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    @KafkaListener(topics = KafkaTopics.MEDIA_CLAIMS_V1, groupId = "${spring.application.name}")
    public void onMediaClaims(String message) {
        JsonNode root = objectMapper.readTree(message);
        String eventType = root.path("eventType").asString();
        if (!"MediaClaimReleased".equals(eventType) && !"MediaClaimPublicityUpdated".equals(eventType)) {
            return;
        }
        UUID eventId = UUID.fromString(root.path("eventId").asString());
        JsonNode payload = root.path("payload");
        UUID assetId = UUID.fromString(payload.path("assetId").asString());
        UUID plantId = UUID.fromString(payload.path("plantId").asString());

        transactionTemplate.executeWithoutResult(status -> {
            if (!inboxStore.tryMarkProcessed(eventId, eventType, clock.instant())) {
                return;
            }
            if ("MediaClaimReleased".equals(eventType)) {
                mediaAssetClaims.release(assetId, plantId);
            } else {
                boolean publiclyVisible = payload.path("publiclyVisible").asBoolean(true);
                mediaAssetClaims.claim(assetId, plantId, publiclyVisible);
            }
        });
    }
}
