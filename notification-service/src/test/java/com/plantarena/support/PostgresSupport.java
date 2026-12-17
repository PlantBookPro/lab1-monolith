package com.plantarena.support;

import org.testcontainers.postgresql.PostgreSQLContainer;

public final class PostgresSupport {

    private static final PostgreSQLContainer POSTGRES =
        new PostgreSQLContainer("postgres:17.5-alpine")
            .withDatabaseName("plantarena")
            .withUsername("postgres")
            .withPassword("postgres")
            .withCommand("postgres", "-c", "max_connections=400");

    static {
        POSTGRES.start();
    }

    private PostgresSupport() {
    }

    public static PostgreSQLContainer postgres() {
        return POSTGRES;
    }
}
