package com.plantarena.shared.event;

/**
 * Имена Kafka-топиков Plant Arena (версионированные контракты лабы №4).
 */
public final class KafkaTopics {

    public static final String PLANT_MODERATION_V1 = "plant.moderation.v1";
    public static final String PLANT_LIFECYCLE_V1 = "plant.lifecycle.v1";
    public static final String TOURNAMENT_LIFECYCLE_V1 = "tournament.lifecycle.v1";
    public static final String MEDIA_CLAIMS_V1 = "media.claims.v1";
    public static final String NOTIFICATION_REQUESTS_V1 = "notification.requests.v1";

    private KafkaTopics() {
    }
}
