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
}

dependencies {
    compileOnly("org.jspecify:jspecify:${shared("deps.jspecify")}")
    compileOnly("org.jetbrains:annotations:26.0.2")
    // Minecraft ships it
    compileOnly("org.slf4j:slf4j-api:2.0.9")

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

    toolchain {
        vendor = JvmVendorSpec.ADOPTIUM
        languageVersion = JavaLanguageVersion.of(17)
    }
}

tasks {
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
