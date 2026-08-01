plugins {
    base
}

allprojects {
    group = "net.challengesmc"
    version = providers.gradleProperty("release_version").getOrElse("1.0.0-SNAPSHOT")

    repositories {
        mavenCentral()
    }
}

tasks.register("pipeline") {
    group = "atlas dump"
    description = "Runs the one-shot Fabric exporter and builds the API with generated key constants."
    dependsOn(":exporter:runClient", ":api:build")
}

project(":api").tasks.matching { it.name == "generateAtlasConstants" }.configureEach {
    mustRunAfter(":exporter:runClient")
}

val release by tasks.registering {
    group = "atlas dump"
    description = "Runs the complete pipeline and publishes the API Maven artifact."
    dependsOn("pipeline", ":api:publish")
}

subprojects {
    pluginManager.withPlugin("maven-publish") {
        tasks.withType<org.gradle.api.publish.maven.tasks.PublishToMavenRepository>().configureEach {
            mustRunAfter(rootProject.tasks.named("pipeline"))
        }
    }
}
