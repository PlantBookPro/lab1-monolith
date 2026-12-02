pluginManagement {
    repositories {
        maven(url = "https://artifactory.tcsbank.ru/artifactory/maven-all")
    }
}

@Suppress("UnstableApiUsage")
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        maven(url = "https://artifactory.tcsbank.ru/artifactory/maven-all")
    }
}

rootProject.name = "plant-arena"

include(
    "shared-lib",
    "shared-web",
    "shared-webflux",
    "eureka-server",
    "config-server",
    "api-gateway",
    "identity-service",
    "media-service",
    "plants-service",
    "moderation-service",
    "geo-service",
    "tournaments-service",
    "feed-service",
)
