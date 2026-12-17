import org.gradle.api.tasks.testing.logging.TestExceptionFormat
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

plugins {
    base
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

val coverageInputs = files()
val verifyCoverage = tasks.register("verifyCoverage") {
    group = "verification"
    description = "Requires more than 70% JaCoCo line coverage in every Java module."
}
tasks.named("check") { dependsOn(verifyCoverage) }

subprojects {
    apply(plugin = "jacoco")
    plugins.withType<JavaPlugin>().configureEach {
        val main = extensions.getByType<SourceSetContainer>().named("main")
        val suites = tasks.withType<Test>()
        val coverageData = fileTree(layout.buildDirectory.dir("jacoco")) {
            include("test.exec", "integrationTest.exec")
        }
        coverageInputs.from(coverageData)
        coverageReport.configure {
            dependsOn(suites)
            executionData(coverageData)
            sourceSets(main.get())
        }
        val moduleName = path
        val moduleCoverageXml = layout.buildDirectory.file("reports/jacoco/combined/coverage.xml")
        val moduleCoverageReport = tasks.register<JacocoReport>("combinedCoverageReport") {
            dependsOn(coverageReport)
            executionData(coverageInputs)
            sourceSets(main.get())
            reports {
                html.required.set(false)
                xml.required.set(true)
                xml.outputLocation.set(moduleCoverageXml)
            }
        }
        val checkModuleCoverage = tasks.register("verifyModuleCoverage") {
            dependsOn(moduleCoverageReport)
            inputs.file(moduleCoverageXml)
            doLast {
                val parser = DocumentBuilderFactory.newInstance().apply {
                    setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false)
                }.newDocumentBuilder()
                val report = parser.parse(moduleCoverageXml.get().asFile).documentElement
                val lines = generateSequence(report.firstChild) { it.nextSibling }
                    .filterIsInstance<Element>()
                    .firstOrNull { it.tagName == "counter" && it.getAttribute("type") == "LINE" }
                    ?: return@doLast
                val covered = lines.getAttribute("covered").toLong()
                val total = covered + lines.getAttribute("missed").toLong()
                logger.lifecycle("$moduleName line coverage: $covered/$total")
                if (covered * 10 <= total * 7) {
                    throw GradleException("$moduleName line coverage is $covered/$total, expected more than 70%")
                }
            }
        }
        verifyCoverage.configure { dependsOn(checkModuleCoverage) }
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
