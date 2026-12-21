plugins {
    kotlin("jvm")
    kotlin("plugin.spring")
    kotlin("plugin.jpa")
    id("org.springframework.boot")
    id("io.spring.dependency-management")
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

dependencyManagement {
    imports {
        mavenBom("software.amazon.awssdk:bom:2.61.4")
    }
}

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("com.fasterxml.jackson.module:jackson-module-kotlin")
    implementation("org.jetbrains.kotlin:kotlin-reflect")
    implementation("org.springdoc:springdoc-openapi-starter-webmvc-ui:2.10.2")
    implementation("software.amazon.awssdk:s3")
    implementation("software.amazon.awssdk:sqs")
    runtimeOnly("com.h2database:h2")

    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.jetbrains.kotlin:kotlin-test-junit5")
    testImplementation("org.testcontainers:junit-jupiter")
    testImplementation("org.testcontainers:localstack")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

// JPA entities must be "open" (non-final) so Hibernate can create proxies.
allOpen {
    annotation("jakarta.persistence.Entity")
    annotation("jakarta.persistence.MappedSuperclass")
    annotation("jakarta.persistence.Embeddable")
}

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile> {
    compilerOptions {
        freeCompilerArgs.add("-Xjsr305=strict")
    }
}

// Default "test" task: fast unit + MockMvc tests, no Docker needed.
tasks.test {
    useJUnitPlatform {
        excludeTags("integration")
    }
}

// "integrationTest": tests tagged "integration" (LocalStack via Testcontainers, needs Docker).
// Runs in CI only: ./gradlew :services:billing-api:integrationTest
val integrationTest by tasks.registering(Test::class) {
    description = "Runs LocalStack integration tests (requires Docker)."
    group = "verification"
    testClassesDirs = sourceSets["test"].output.classesDirs
    classpath = sourceSets["test"].runtimeClasspath
    useJUnitPlatform {
        includeTags("integration")
    }
}

// Silences the JDK 21 warning about Mockito's agent being loaded dynamically.
tasks.withType<Test>().configureEach {
    jvmArgs("-XX:+EnableDynamicAgentLoading", "-Xshare:off")
}

// Only build the executable Spring Boot jar (no extra "-plain" jar), which keeps the Dockerfile simple.
tasks.named<Jar>("jar") {
    enabled = false
}
