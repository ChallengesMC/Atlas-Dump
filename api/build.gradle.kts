plugins {
    `java-library`
    `maven-publish`
}

val adventureVersion = "4.26.1"
val javaVersion = providers.gradleProperty("java_version").map(String::toInt).getOrElse(21)
val generatedAtlasSources = layout.buildDirectory.dir("generated/sources/atlas-keys/java/main")
val atlasDataDirectory = rootProject.layout.projectDirectory.dir("data")
val generator = sourceSets.create("generator")
val atlasKeys = sourceSets.create("atlasKeys") {
    java.srcDir(generatedAtlasSources)
    compileClasspath += sourceSets.main.get().output
    runtimeClasspath += output + compileClasspath
}

base {
    archivesName = "atlas-dump-api"
}

java {
    toolchain.languageVersion = JavaLanguageVersion.of(javaVersion)
    withSourcesJar()
}

tasks.withType<JavaCompile>().configureEach {
    options.release = 21
}

dependencies {
    api("com.google.code.gson:gson:2.13.2")
    api("net.kyori:adventure-key:$adventureVersion")

    add(generator.implementationConfigurationName, "com.google.code.gson:gson:2.13.2")
    add(generator.implementationConfigurationName, "net.kyori:adventure-key:$adventureVersion")
    add(atlasKeys.implementationConfigurationName, "net.kyori:adventure-key:$adventureVersion")

    testImplementation(platform("org.junit:junit-bom:6.0.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

val generateAtlasConstants = tasks.register<JavaExec>("generateAtlasConstants") {
    group = "atlas dump"
    description = "Generates Adventure Key constants from the exported atlas JSON files."
    dependsOn(tasks.named(generator.classesTaskName))

    classpath = generator.runtimeClasspath
    mainClass = "net.challengesmc.atlasdump.generator.AtlasConstantsGenerator"
    args(atlasDataDirectory.asFile.absolutePath, generatedAtlasSources.get().asFile.absolutePath)

    inputs.files(fileTree(atlasDataDirectory) { include("**/*.json") })
        .withPathSensitivity(PathSensitivity.RELATIVE)
    outputs.dir(generatedAtlasSources)
}

tasks.named(atlasKeys.compileJavaTaskName) {
    dependsOn(generateAtlasConstants)
}

val baseJar = tasks.register<Jar>("baseJar") {
    description = "Builds the runtime API used to launch the exporter, without generated constants."
    archiveClassifier = "base"
    from(sourceSets.main.get().output)
    dependsOn(tasks.classes)
}

configurations.create("exporterElements") {
    isCanBeConsumed = true
    isCanBeResolved = false
    outgoing.artifact(baseJar)
    outgoing.capability("${project.group}:${project.name}-base:${project.version}")
}

tasks.jar {
    from(atlasKeys.output)
    dependsOn(tasks.named(atlasKeys.classesTaskName))
}

tasks.named<Jar>("sourcesJar") {
    from(generatedAtlasSources)
    dependsOn(generateAtlasConstants)
}

tasks.test {
    useJUnitPlatform()
}

publishing {
    publications {
        create<MavenPublication>("mavenJava") {
            artifactId = "atlas-dump"
            from(components["java"])
        }
    }
    repositories {
        maven {
            name = "GitHubPackages"
            val repository = providers.environmentVariable("GITHUB_REPOSITORY")
                .orElse(providers.gradleProperty("github_repository"))
                .getOrElse("OWNER/REPOSITORY")
            url = uri("https://maven.pkg.github.com/$repository")
            credentials {
                username = providers.environmentVariable("GITHUB_ACTOR").orNull
                password = providers.environmentVariable("GITHUB_TOKEN").orNull
            }
        }
    }
}
