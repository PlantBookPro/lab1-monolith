import org.gradle.api.tasks.testing.logging.TestExceptionFormat

plugins {
    id("org.springframework.boot") version "4.0.8" apply false
    id("io.spring.dependency-management") version "1.1.7" apply false
}

allprojects {
    group = "com.plantarena"
    version = "0.2.0-SNAPSHOT"
}

subprojects {
    plugins.withType<JavaPlugin>().configureEach {
        extensions.configure<JavaPluginExtension> {
            toolchain { languageVersion = JavaLanguageVersion.of(21) }
        }
    }
    tasks.withType<Test>().configureEach {
        useJUnitPlatform()
        // Tests supply their own dependencies and must not contact a running lab.
        systemProperty("spring.cloud.config.enabled", "false")
        systemProperty("eureka.client.enabled", "false")
        testLogging {
            events("failed")
            exceptionFormat = TestExceptionFormat.SHORT
        }
    }
}
