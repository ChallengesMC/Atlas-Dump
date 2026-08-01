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
        id("net.fabricmc.fabric-loom") version loomVersion
    }
}

rootProject.name = "atlas-dump"

include("api", "exporter")

val minecraftVersion = providers.gradleProperty("minecraft_version").get()
if (!minecraftVersion.startsWith("1.")) {
    project(":exporter").buildFileName = "build.nonobfuscated.gradle.kts"
}
