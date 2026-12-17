package com.plantarena.feed;

import com.plantarena.feed.infrastructure.client.TournamentsDirectoryClient;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import reactivefeign.spring.config.EnableReactiveFeignClients;

@SpringBootApplication(scanBasePackages = {"com.plantarena.feed", "com.plantarena.shared.webflux"})
@EnableFeignClients(basePackages = "com.plantarena.feed.infrastructure.client")
@EnableReactiveFeignClients(clients = TournamentsDirectoryClient.class)
public class FeedServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(FeedServiceApplication.class, args);
    }
}
