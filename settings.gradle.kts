pluginManagement {
    val mirror = providers.gradleProperty("plantarenaRepositoryUrl")
        .orElse(providers.environmentVariable("PLANTARENA_REPOSITORY_URL"))
        .orNull?.takeIf { it.isNotBlank() }
    repositories {
        if (mirror != null) {
            maven(url = mirror)
        } else {
            gradlePluginPortal()
            mavenCentral()
        }
    }
}

@Suppress("UnstableApiUsage")
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    val mirror = providers.gradleProperty("plantarenaRepositoryUrl")
        .orElse(providers.environmentVariable("PLANTARENA_REPOSITORY_URL"))
        .orNull?.takeIf { it.isNotBlank() }
    repositories {
        maven(url = mirror ?: "https://repo.maven.apache.org/maven2")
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
    "file-service",
    "notification-service",
)
