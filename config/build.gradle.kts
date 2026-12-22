// The config library: plain Java, so that it is built once for every Minecraft version and can be used without the mod.
// Stonecutter does not preprocess it.
plugins {
    `java-library`
    `maven-publish`
}

val shared = providers.fileContents(rootProject.layout.projectDirectory.file("stonecutter.properties.toml")).asText.get()

fun shared(key: String): String = Regex("""(?m)^${Regex.escape(key)} = "(.*)"$""").find(shared)!!.groupValues[1]

group = shared("mod.group")
version = shared("mod.version")
base.archivesName = "assembler-config"

repositories {
    mavenCentral()
    maven("https://maven.fabricmc.net/") { name = "FabricMC" }
    maven("https://maven.neoforged.net/releases/") { name = "NeoForged" }
    maven("https://maven.minecraftforge.net/") { name = "MinecraftForge" }
}

dependencies {
    compileOnly("org.jspecify:jspecify:${shared("deps.jspecify")}")
    compileOnly("org.jetbrains:annotations:26.0.2")
    // Minecraft ships it
    compileOnly("org.slf4j:slf4j-api:2.0.9")

    // Only to ask whichever loader is there for its config directory
    compileOnly("net.fabricmc:fabric-loader:0.18.4") { isTransitive = false }
    compileOnly("net.neoforged.fancymodloader:loader:4.0.44") { isTransitive = false }
    compileOnly("net.minecraftforge:fmlloader:1.20.1-47.4.29") { isTransitive = false }

    testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testImplementation("org.slf4j:slf4j-api:2.0.9")
    testImplementation("org.jspecify:jspecify:${shared("deps.jspecify")}")
}

java {
    withSourcesJar()
    // That of the oldest Minecraft version the mod supports
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17

    // Newer than the target, to read NeoForge's loader
    toolchain {
        vendor = JvmVendorSpec.ADOPTIUM
        languageVersion = JavaLanguageVersion.of(21)
    }
}

configurations.compileClasspath {
    attributes.attribute(TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE, 21)
}

tasks {
    compileJava {
        options.release = 17
    }

    test {
        useJUnitPlatform()
    }

    // Under the name the other projects use, so that `buildAll` tests and collects this one too
    register<Copy>("buildAndCollect") {
        group = "build"
        dependsOn(test)
        from(jar.flatMap { it.archiveFile }, named<Jar>("sourcesJar").flatMap { it.archiveFile })
        into(rootProject.layout.buildDirectory.file("libs/${project.version}"))
    }
}

publishing {
    repositories {
        val mavenUsername: String? = providers.environmentVariable("MAVEN_USERNAME").orNull
        val mavenPassword: String? = providers.environmentVariable("MAVEN_PASSWORD").orNull
        if (mavenUsername != null && mavenPassword != null) maven(shared("publish.maven_url")) {
            name = "Maven"
            credentials {
                username = mavenUsername
                password = mavenPassword
            }
        }
    }

    publications {
        register<MavenPublication>("maven") {
            artifactId = "assembler-config"
            from(components["java"])
        }
    }
}
