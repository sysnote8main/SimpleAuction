plugins {
    `java-library`
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.kapt)
    id("com.gradleup.shadow") version "9.0.0-beta4"
}

group = "com.sysnote8"
version = "0.1.0-SNAPSHOT"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

kotlin {
    jvmToolchain(21)
}

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://jitpack.io")
}

dependencies {
    // Kotlin stdlib
    implementation(libs.kotlin.stdlib)

    // Paper API (provided by server at runtime)
    compileOnly("io.papermc.paper:paper-api:1.21.4-R0.1-SNAPSHOT")

    // Paper API for tests
    testImplementation("io.papermc.paper:paper-api:1.21.4-R0.1-SNAPSHOT")

    // DI: Dagger 2
    implementation(libs.dagger)
    kapt(libs.dagger.compiler)

    // Database: JDBI 3.x
    implementation(libs.jdbi3.core)
    implementation(libs.jdbi3.sqlobject)

    // Database: HikariCP + Flyway
    implementation(libs.hikaricp)
    implementation(libs.flyway.core)

    // Economy: Vault (soft dependency, compile-only)
    compileOnly(libs.vault)

    // Runtime database drivers
    runtimeOnly(libs.sqlite.jdbc)
    runtimeOnly(libs.mysql.connector)

    // Logging (provided by Paper at runtime)
    compileOnly(libs.slf4j)

    // Annotations
    compileOnly(libs.jetbrains.annotations)

    // ─── Test dependencies ───
    testImplementation(libs.junit.jupiter.api)
    testImplementation(libs.junit.jupiter.params)
    testRuntimeOnly(libs.junit.jupiter.engine)
    testImplementation(libs.mockito.core)
    testImplementation(libs.mockito.junit.jupiter)
    testImplementation(libs.mockito.kotlin)
    testImplementation(libs.h2)
}

tasks {
    compileKotlin {
        kotlinOptions {
            jvmTarget = "21"
            freeCompilerArgs = listOf("-Xjsr305=strict")
        }
    }

    kapt {
        correctErrorTypes = true
    }

    processResources {
        filteringCharset = Charsets.UTF_8.name()
        filesMatching("plugin.yml") {
            expand(
                "name" to rootProject.name,
                "version" to project.version,
                "description" to project.description,
            )
        }
    }

    test {
        useJUnitPlatform()
        testLogging {
            events("passed", "skipped", "failed")
            showExceptions = true
            showStandardStreams = true
        }
    }

    shadowJar {
        archiveClassifier.set("")
        archiveBaseName.set("SimpleAuction")

        // Relocate Dagger to avoid conflicts with other plugins
        relocate("dagger", "com.sysnote8.simpleauction.libs.dagger")
        relocate("javax.inject", "com.sysnote8.simpleauction.libs.javax.inject")

        // Relocate JDBI and dependencies
        relocate("org.jdbi", "com.sysnote8.simpleauction.libs.jdbi")
        relocate("com.zaxxer.hikari", "com.sysnote8.simpleauction.libs.hikari")
        relocate("org.flywaydb", "com.sysnote8.simpleauction.libs.flyway")

        // Exclude signing metadata from relocated jars
        exclude("META-INF/*.SF")
        exclude("META-INF/*.DSA")
        exclude("META-INF/*.RSA")
        exclude("META-INF/LICENSE")
        exclude("META-INF/NOTICE")
        exclude("META-INF/LICENSE.txt")
        exclude("META-INF/NOTICE.txt")

        // Merge service files (Flyway needs this)
        mergeServiceFiles()
    }

    build {
        dependsOn(shadowJar)
    }
}
