plugins {
    id("net.fabricmc.fabric-loom-remap")
}

val minecraftVersion = providers.gradleProperty("minecraft_version")
val loaderVersion = providers.gradleProperty("loader_version")
val fabricApiVersion = providers.gradleProperty("fabric_api_version")
val javaVersion = providers.gradleProperty("java_version").map(String::toInt).getOrElse(21)

base {
    archivesName = "atlas-dump-exporter"
}

java {
    toolchain.languageVersion = JavaLanguageVersion.of(javaVersion)
    withSourcesJar()
}

tasks.named<JavaExec>("runClient") {
    systemProperty("atlas.dump.dataDir", rootProject.file("data").absolutePath)
}

dependencies {
    minecraft("com.mojang:minecraft:${minecraftVersion.get()}")
    mappings(loom.officialMojangMappings())
    modImplementation("net.fabricmc:fabric-loader:${loaderVersion.get()}")
    modImplementation("net.fabricmc.fabric-api:fabric-api:${fabricApiVersion.get()}")

    implementation(project(path = ":api", configuration = "exporterElements"))
    include(project(path = ":api", configuration = "exporterElements"))
    implementation("net.kyori:adventure-key:4.26.1")
    include("com.google.code.gson:gson:2.13.2")
    include("net.kyori:adventure-key:4.26.1")
    include("net.kyori:examination-api:1.3.0")
    include("net.kyori:examination-string:1.3.0")
    include("org.jetbrains:annotations:26.0.2-1")
}

tasks.processResources {
    val properties = mapOf(
        "version" to project.version,
        "minecraft_version" to minecraftVersion.get(),
        "loader_version" to loaderVersion.get(),
        "java_version" to javaVersion
    )
    inputs.properties(properties)
    filesMatching("fabric.mod.json") {
        expand(properties)
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.release = javaVersion
}
