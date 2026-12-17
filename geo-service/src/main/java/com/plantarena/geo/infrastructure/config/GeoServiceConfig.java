package com.plantarena.geo.infrastructure.config;

import com.plantarena.geo.application.GeoClusteringSettings;
import com.plantarena.geo.application.gateway.ClusterSnapshotRepository;
import com.plantarena.geo.application.usecase.ClusterAssignmentService;
import com.plantarena.geo.domain.ClusteringPolicy;
import com.plantarena.geo.domain.GeohashClusteringPolicy;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import java.time.Clock;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GeoServiceConfig {

    @Bean
    public Clock utcClock() {
        return Clock.systemUTC();
    }

    @Bean
    public GeoClusteringSettings geoClusteringSettings(
            @Value("${plantarena.geo.geohash-precision:4}") int geohashPrecision) {
        return new GeoClusteringSettings(geohashPrecision);
    }

    @Bean
    public ClusteringPolicy geohashClusteringPolicy(GeoClusteringSettings settings) {
        return new GeohashClusteringPolicy(settings.geohashPrecision());
    }

    @Bean
    public ClusterAssignmentService clusterAssignmentService(ClusterSnapshotRepository repository,
                                                             ClusteringPolicy clusteringPolicy,
                                                             Clock clock) {
        return new ClusterAssignmentService(repository, clusteringPolicy, clock);
    }

    @Bean
    public OpenAPI geoOpenApi() {
        return new OpenAPI().info(new Info()
            .title("Plant Arena Geo Service API").version("1")
            .description("Гео-кластеризация: фиксация кластеров эпох по geohash, внутренние эндпоинты"));
    }
}
