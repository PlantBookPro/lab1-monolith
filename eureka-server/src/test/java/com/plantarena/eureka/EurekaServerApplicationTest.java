package com.plantarena.eureka;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    useMainMethod = SpringBootTest.UseMainMethod.ALWAYS, properties = "eureka.client.enabled=true")
class EurekaServerApplicationTest {

    @Value("${local.server.port}")
    private int port;

    @Test
    void exposesHealthEndpoint() {
        String health = RestClient.create("http://localhost:" + port)
            .get().uri("/actuator/health").retrieve().body(String.class);

        assertThat(health).contains("\"status\":\"UP\"");
    }
}
