import org.gradle.api.tasks.testing.logging.TestExceptionFormat

plugins {
    jacoco
    id("org.springframework.boot") version "4.0.8" apply false
    id("io.spring.dependency-management") version "1.1.7" apply false
}

allprojects {
    group = "com.plantarena"
    version = "0.2.0-SNAPSHOT"
}

val coverageReport = tasks.register<JacocoReport>("jacocoTestReport") {
    group = "verification"
    description = "Reports code coverage across all modules and test suites."
    reports {
        html.required.set(true)
        html.outputLocation.set(layout.buildDirectory.dir("reports/jacoco/aggregate/html"))
        xml.required.set(true)
    }
}

subprojects {
    apply(plugin = "jacoco")
    plugins.withType<JavaPlugin>().configureEach {
        val main = extensions.getByType<SourceSetContainer>().named("main")
        val suites = tasks.withType<Test>()
        val coverageData = fileTree(layout.buildDirectory.dir("jacoco")) {
            include("test.exec", "integrationTest.exec")
        }
        coverageReport.configure {
            dependsOn(suites)
            executionData(coverageData)
            sourceSets(main.get())
        }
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
