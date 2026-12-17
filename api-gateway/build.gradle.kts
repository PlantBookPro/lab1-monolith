plugins {
    `java`
    id("org.springframework.boot")
    id("io.spring.dependency-management")
}

dependencyManagement {
    imports {
        mavenBom("org.springframework.boot:spring-boot-dependencies:${libs.versions.springBoot.get()}")
        mavenBom("org.springframework.cloud:spring-cloud-dependencies:${libs.versions.springCloud.get()}")
    }
}

dependencies {
    implementation(libs.gateway.webflux)
    implementation(libs.openapi.webflux)
    implementation(libs.eureka.client)
    implementation(libs.circuitbreaker)
    implementation(libs.spring.boot.actuator)
    testImplementation(libs.spring.boot.test)
    testImplementation(libs.spring.boot.webflux.test)
}
