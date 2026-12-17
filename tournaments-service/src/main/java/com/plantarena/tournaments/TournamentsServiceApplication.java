package com.plantarena.tournaments;

import com.plantarena.tournaments.infrastructure.client.GeoClustersClient;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import reactivefeign.spring.config.EnableReactiveFeignClients;

@SpringBootApplication(scanBasePackages = {"com.plantarena.tournaments", "com.plantarena.shared.webflux"})
@EnableFeignClients(basePackages = "com.plantarena.tournaments.infrastructure.client")
@EnableReactiveFeignClients(clients = GeoClustersClient.class)
public class TournamentsServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(TournamentsServiceApplication.class, args);
    }
}
