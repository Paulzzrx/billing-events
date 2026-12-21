// Root build: only declares plugin versions. Each service has its own build file.
plugins {
    id("org.springframework.boot") version "3.5.16" apply false
    id("io.spring.dependency-management") version "1.1.7" apply false
    kotlin("jvm") version "1.9.25" apply false
    kotlin("plugin.spring") version "1.9.25" apply false
    kotlin("plugin.jpa") version "1.9.25" apply false
}

allprojects {
    group = "com.paulzzrx"
    version = "0.1.0"

    repositories {
        mavenCentral()
    }
}
