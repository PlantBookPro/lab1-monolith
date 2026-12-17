package com.plantarena.feed;

import com.plantarena.feed.application.gateway.OwnerDirectory;
import com.plantarena.feed.application.gateway.PlantCatalog;
import com.plantarena.feed.infrastructure.client.TournamentsDirectoryClient;
import com.plantarena.feed.infrastructure.messaging.FeedKafkaConsumer;
import com.plantarena.support.PostgresSupport;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class FeedProjectionIT {

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        var postgres = PostgresSupport.postgres();
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private FeedKafkaConsumer consumer;

    @Value("${local.server.port}")
    private int port;

    @MockitoBean
    private PlantCatalog plants;

    @MockitoBean
    private OwnerDirectory owners;

    @MockitoBean
    private TournamentsDirectoryClient tournaments;

    @Test
    void projectsAWindowOnceAndRemovesItWhenClosed() {
        var session = UUID.randomUUID();
        when(tournaments.activeSession("guest-token"))
            .thenReturn(Mono.just(new TournamentsDirectoryClient.ActiveSessionResponse(session)));
        when(tournaments.votedEntryIds("GUEST:" + session)).thenReturn(Flux.empty());
        var window = UUID.randomUUID();
        var plant = UUID.randomUUID();
        var owner = UUID.randomUUID();
        var entry = UUID.randomUUID();
        var now = Instant.now();
        when(plants.findPlant(plant)).thenReturn(
            Optional.of(new PlantCatalog.PlantView(plant, UUID.randomUUID(), "Fern", "ALIVE")));
        when(owners.findOwner(owner)).thenReturn(Optional.of(new OwnerDirectory.OwnerView(owner, "Gardener")));

        String opened = """
            {"eventType":"VotingWindowOpened","eventId":"%s","payload":{
                "windowId":"%s","tournamentId":"%s","scope":"QUALIFICATION","closesAt":"%s",
                "participants":[{"entryId":"%s","userId":"%s","plantId":"%s","joinedAt":"%s"}]
            }}
            """.formatted(UUID.randomUUID(), window, UUID.randomUUID(), now.plusSeconds(600),
            entry, owner, plant, now.minusSeconds(5));
        consumer.onTournamentLifecycle(opened);
        consumer.onTournamentLifecycle(opened);

        var web = WebTestClient.bindToServer().baseUrl("http://localhost:" + port)
            .defaultHeader("X-Guest-Token", "guest-token").build();
        web.get().uri("/api/v1/feed").exchange().expectStatus().isOk()
            .expectBody().jsonPath("$.items.length()").isEqualTo(1)
            .jsonPath("$.items[0].entryId").isEqualTo(entry.toString())
            .jsonPath("$.items[0].owner.displayName").isEqualTo("Gardener");

        consumer.onTournamentLifecycle("""
            {"eventType":"VotingWindowClosed","eventId":"%s","payload":{"windowId":"%s"}}
            """.formatted(UUID.randomUUID(), window));
        web.get().uri("/api/v1/feed").exchange().expectStatus().isOk()
            .expectBody().jsonPath("$.items.length()").isEqualTo(0);
    }
}
