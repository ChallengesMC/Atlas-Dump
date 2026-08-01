pluginManagement {
    val loomVersion = providers.gradleProperty("loom_version").get()

    repositories {
        maven("https://maven.fabricmc.net/") {
            name = "Fabric"
        }
        mavenCentral()
        gradlePluginPortal()
    }

    plugins {
        id("net.fabricmc.fabric-loom-remap") version loomVersion
    }
}

rootProject.name = "atlas-dump"

include("api", "exporter")
