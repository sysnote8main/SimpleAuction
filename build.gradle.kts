plugins {
    `java-library`
    id("com.gradleup.shadow") version "9.0.0-beta4"
}

group = "com.github.sysnote8main"
version = "0.1.0-SNAPSHOT"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://jitpack.io")
}

dependencies {
    // Paper API (provided by server at runtime)
    compileOnly("io.papermc.paper:paper-api:1.21.4-R0.1-SNAPSHOT")

    // Paper API for tests
    testImplementation("io.papermc.paper:paper-api:1.21.4-R0.1-SNAPSHOT")

    // DI: Google Guice + AssistedInject
    implementation(libs.guice)
    implementation(libs.guice.assistedinject)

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
    testImplementation(libs.h2)
}

tasks {
    compileJava {
        options.encoding = Charsets.UTF_8.name()
        options.release.set(21)
    }

    javadoc {
        options.encoding = Charsets.UTF_8.name()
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

        // Relocate Guice to avoid conflicts with other plugins
        relocate("com.google.inject", "com.github.sysnote8main.simpleauction.libs.guice")
        relocate("com.google.common", "com.github.sysnote8main.simpleauction.libs.guava")
        relocate("org.aopalliance", "com.github.sysnote8main.simpleauction.libs.aopalliance")
        relocate("jakarta.inject", "com.github.sysnote8main.simpleauction.libs.jakarta.inject")

        // Relocate JDBI and dependencies
        relocate("org.jdbi", "com.github.sysnote8main.simpleauction.libs.jdbi")
        relocate("com.zaxxer.hikari", "com.github.sysnote8main.simpleauction.libs.hikari")
        relocate("org.flywaydb", "com.github.sysnote8main.simpleauction.libs.flyway")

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
