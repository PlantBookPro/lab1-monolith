package com.plantarena.gateway;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;
import reactor.netty.DisposableServer;
import reactor.netty.http.server.HttpServer;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = "eureka.client.enabled=false")
@AutoConfigureWebTestClient
class GatewayRoutesTest {

    private static final String[] SERVICES = {"identity-service", "media-service",
        "plants-service", "moderation-service", "geo-service", "tournaments-service", "feed-service"};
    private static final DisposableServer UPSTREAM = HttpServer.create().port(0)
        .handle((request, response) -> response.sendString(Mono.just(request.uri())))
        .bindNow();

    @DynamicPropertySource
    static void discovery(DynamicPropertyRegistry properties) {
        for (String service : SERVICES) {
            properties.add("spring.cloud.discovery.client.simple.instances." + service + "[0].uri",
                () -> "http://localhost:" + UPSTREAM.port());
        }
    }

    @Autowired
    private WebTestClient client;

    @LocalServerPort
    private int port;

    @AfterAll
    static void stopUpstream() {
        UPSTREAM.disposeNow();
    }

    @ParameterizedTest
    @ValueSource(strings = {"identity-service", "media-service", "plants-service",
        "moderation-service", "geo-service", "tournaments-service", "feed-service"})
    void internalApisAreNotRouted(String service) {
        client.get().uri("/" + service + "/internal/actors/test").exchange()
            .expectStatus().isNotFound();
        client.post().uri("/" + service + "/internal/plants/test/death").exchange()
            .expectStatus().isNotFound();
        client.get().uri("/" + service.toUpperCase(java.util.Locale.ROOT) + "/internal/test")
            .exchange().expectStatus().isNotFound();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "/identity-service/swagger-ui/../internal/actors/test",
        "/identity-service/swagger-ui/%2e%2e/internal/actors/test",
        "/identity-service/v3/api-docs/../../internal/actors/test"
    })
    void traversalThroughSwaggerIsNotForwarded(String path) {
        client.get().uri(java.net.URI.create("http://localhost:" + port + path))
            .exchange().expectStatus().isNotFound();
    }

    @Test
    void swaggerRemainsAvailableThroughServicePrefix() {
        client.get().uri("/identity-service/swagger-ui/index.html").exchange()
            .expectStatus().isOk().expectBody(String.class).isEqualTo("/swagger-ui/index.html");
        client.get().uri("/identity-service/v3/api-docs/swagger-config").exchange()
            .expectStatus().isOk().expectBody(String.class).isEqualTo("/v3/api-docs/swagger-config");
    }

    @Test
    void loginIsRoutedToIdentity() {
        client.post().uri("/api/v1/auth/login").exchange()
            .expectStatus().isOk().expectBody(String.class).isEqualTo("/api/v1/auth/login");
    }

    @Test
    void publicApiAndDemoJobsAreStillRouted() {
        client.get().uri("/api/v1/me").exchange().expectStatus().isOk()
            .expectBody(String.class).isEqualTo("/api/v1/me");
        client.post().uri("/api/v1/internal/demo/jobs/run-due").exchange().expectStatus().isOk();
        client.get().uri("/internal/actors/test").exchange().expectStatus().isNotFound();
    }
}
