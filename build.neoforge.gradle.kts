import me.modmuss50.mpp.ReleaseType
import dev.kikugie.stonecutter.controller.task.StonecutterTaskMutexService

plugins {
    id("net.neoforged.moddev")
    id("me.modmuss50.mod-publish-plugin")
    `maven-publish`
    `java-library`
    alias(ft.plugins.default)
    alias(ft.plugins.neoforge)
}

// DO NOT set group = ...!
version = "${sc.properties["mod.version"]}+${sc.current.version}"
base.archivesName = "${sc.properties["mod.id"]}-neoforge"

val requiredJava: JavaVersion = when {
    sc.current.parsed >= "26.1" -> JavaVersion.VERSION_25
    sc.current.parsed >= "1.20.5" -> JavaVersion.VERSION_21
    else -> JavaVersion.VERSION_17
}

// This can be used for publishing on Modrinth and Curseforge
val compatibleVersions: List<String> = sc.properties.rawOrNull("mod", "mc_releases")
    ?.asList().orEmpty().map { it.toString() }

// Adds the `client` source set used by Fabric to the main sources.
// NeoForge doesn't support split sources, so this option only mimics them, and relies on Fabric to verify the code.
sourceSets {
    main {
        java.srcDir("src/client/java")
        resources.srcDir("src/client/resources")
    }
}

// Demos of the library, run with `runTestmodClient`. Never part of the published jar.
val testmod: SourceSet = sourceSets.create("testmod") {
    compileClasspath += sourceSets.main.get().output
    runtimeClasspath += sourceSets.main.get().output
}

configurations.named("testmodImplementation") { extendsFrom(configurations.implementation.get()) }
configurations.named("testmodCompileOnly") { extendsFrom(configurations.compileOnly.get()) }
configurations.named("testmodRuntimeOnly") { extendsFrom(configurations.runtimeOnly.get()) }

neoForge {
    version = sc.properties["deps.neo_loader"]

    // Only possible once the loader version above has enabled mod development
    addModdingDependenciesTo(testmod)

    mods {
        register(sc.properties["mod.id"]) {
            sourceSet(sourceSets.main.get())
        }
        register("${sc.properties["mod.id"]}_testmod") {
            sourceSet(testmod)
        }
    }

    runs {
        register("testmodClient") {
            gameDirectory = rootProject.file("run")
            client()
            sourceSet = testmod
        }

        register("client") {
            gameDirectory = rootProject.file("run") // Shares the run directory between versions
            client()
            loadedMods = listOf(mods.getByName(sc.properties["mod.id"]))
        }
    }
}

// Declared after the loader block, which creates `additionalRuntimeClasspath`
dependencies {
    // Bundled in the mod jar. Not transitive, as Minecraft already provides what these need.
    fun bundle(notation: String) {
        api(notation) { isTransitive = false }
        jarJar(notation) { isTransitive = false }
    }

    fun bundleImGui(notation: String) {
        bundle(notation)
        // Before 26.1, development runs do not see plain libraries otherwise
        if (sc.current.parsed < "26.1") "additionalRuntimeClasspath"(notation) { isTransitive = false }
    }

    compileOnly("org.jspecify:jspecify:${sc.properties["deps.jspecify"]}")

    // The config library, which mods can also use without this one
    api(project(":assembler-config"))
    jarJar(project(":assembler-config"))
    // Before 26.1, development runs do not see plain libraries otherwise
    if (sc.current.parsed < "26.1") "additionalRuntimeClasspath"(project(":assembler-config"))

    // Yumi Commons, for events shared between loaders. Not bundled here, as the foundation library below already does
    listOf("core", "collections", "event").forEach {
        api("dev.yumi.commons:yumi-commons-$it:${sc.properties["deps.yumi_commons"]}") { isTransitive = false }
    }

    // Yumi's Minecraft foundation library
    val foundation = "dev.yumi.mc.core:yumi-mc-foundation:${sc.properties["deps.yumi_foundation"]}"
    val mojmap: ExternalModuleDependency.() -> Unit = {
        isTransitive = false
        // Before 26.1, the library also ships a jar with intermediary names, for Fabric
        if (sc.current.parsed < "26.1") attributes {
            attribute(Attribute.of("net.minecraft.mappings", String::class.java), "mojmap")
        }
    }
    api(foundation, mojmap)
    jarJar(foundation, mojmap)

    // Dear ImGui, relocated so that other mods can bring a copy of their own (see Assembler-Team/assembler-imgui)
    bundleImGui("com.macuguita:assembler-imgui-binding:${sc.properties["deps.imgui"]}")
    if (sc.current.parsed < "26.4") bundleImGui("com.macuguita:assembler-imgui-lwjgl3:${sc.properties["deps.imgui"]}")
    bundleImGui("com.macuguita:assembler-imgui-natives-windows:${sc.properties["deps.imgui"]}")
    bundleImGui("com.macuguita:assembler-imgui-natives-linux:${sc.properties["deps.imgui"]}")
    bundleImGui("com.macuguita:assembler-imgui-natives-macos:${sc.properties["deps.imgui"]}")
}

fletchingTable {
    // Converts the class tweaker into an access transformer and interface injection data
    neoforge.configure(sourceSets.main) {}

    // Registers classes annotated with `@Mixin` in the mixin config
    mixins.configure(sourceSets.main) {
        mixin("assembler_core.mixins.json")
        mixin("assembler_core.client.mixins.json", "client") { env("CLIENT") }
    }
}

java {
    withSourcesJar()
    targetCompatibility = requiredJava
    sourceCompatibility = requiredJava

    toolchain {
        vendor = JvmVendorSpec.ADOPTIUM
        languageVersion = JavaLanguageVersion.of(requiredJava.majorVersion)
    }
}

tasks {
    processResources {
        fun MutableMap<String, String>.register(key: String, property: String) {
            val value: String = sc.properties[property]
            inputs.property(key, value)
            set(key, value)
        }

        val props = buildMap {
            register("id", "mod.id")
            register("name", "mod.name")
            register("version", "mod.version")
            register("minecraft", "mod.mc_compat")
            register("license", "mod.license")
            register("description", "mod.description")
        }

        filesMatching("META-INF/neoforge.mods.toml") { expand(props) }

        val mixinJava = "JAVA_${requiredJava.majorVersion}"
        inputs.property("java", mixinJava)
        filesMatching("*.mixins.json") { expand("java" to mixinJava) }

        exclude("fabric.mod.json", "META-INF/mods.toml", "pack.mcmeta", "*.classtweaker", "**/.DS_Store")
    }

    named("createMinecraftArtifacts") {
        dependsOn("stonecutterGenerate")

        // NeoForge recompiling multiple versions in parallel can slow down the system
        usesService(StonecutterTaskMutexService.create(gradle, name))
    }

    named<ProcessResources>("processTestmodResources") {
        val props = mapOf("license" to sc.properties["mod.license"])
        inputs.properties(props)
        filesMatching("META-INF/neoforge.mods.toml") { expand(props) }
        exclude("fabric.mod.json", "META-INF/mods.toml", "pack.mcmeta", "**/.DS_Store")
    }

    register<Copy>("buildAndCollect") {
        group = "build"
        // Compiles the test mod too, so that `buildAll` notices when it breaks
        dependsOn(testmod.classesTaskName)
        description = "Builds mod jars and copies results to `build/libs/{mod version}/`"

        inputs.property("version", sc.properties["mod.version"])
        from(jar.flatMap { it.archiveFile }, named<Jar>("sourcesJar").flatMap { it.archiveFile })
        into(rootProject.layout.buildDirectory.file("libs/${sc.properties["mod.version"]}"))
    }

    // The published mod names the config library as a dependency, so publishing one publishes the other
    named("publishToMavenLocal") { dependsOn(":assembler-config:publishToMavenLocal") }
    named("publish") { dependsOn(":assembler-config:publish") }

    withType<AbstractPublishToMaven>().configureEach {
        usesService(StonecutterTaskMutexService.create(gradle, name))
    }
}

publishMods {
    val modrinthToken: String? = env.fetchOrNull("MODRINTH_TOKEN")
    val publishMr: Boolean = sc.properties.getAs("publish.modrinth")
    val curseforgeToken: String? = env.fetchOrNull("CURSEFORGE_TOKEN")
    val publishCf: Boolean = sc.properties.getAs("publish.curseforge")
    val releaseToken: String? = env.fetchOrNull("GITHUB_TOKEN")
    val publishRelease: Boolean = sc.properties.getAs("publish.github")

    dryRun = sc.properties.getAs<Boolean>("publish.dry_run")
        || (publishMr && modrinthToken == null)
        || (publishCf && curseforgeToken == null)
        || (publishRelease && releaseToken == null)
    type = ReleaseType.of(sc.properties["publish.status"])
    file = tasks.jar.flatMap { it.archiveFile }
    additionalFiles.from(tasks.named<Jar>("sourcesJar").flatMap { it.archiveFile })
    displayName = "${sc.properties["mod.name"]} NeoForge ${sc.properties["mod.version"]} for ${sc.current.version}"
    changelog = providers.fileContents(rootProject.layout.projectDirectory.file("CHANGELOG-latest.md")).asText
    modLoaders.add("neoforge")

    if (publishMr) modrinth {
        projectId = sc.properties["publish.modrinth_id"]
        accessToken = modrinthToken
        minecraftVersions.addAll(compatibleVersions)
    }

    if (publishCf) curseforge {
        projectId = sc.properties["publish.curseforge_id"]
        accessToken = curseforgeToken
        minecraftVersions.addAll(compatibleVersions)
        client = true
        server = true
    }

    if (publishRelease) github {
        accessToken = releaseToken
        parent(rootProject.tasks.named("publishGithub"))
    }
}

publishing {
    repositories {
        val mavenUsername: String? = env.fetchOrNull("MAVEN_USERNAME")
        val mavenPassword: String? = env.fetchOrNull("MAVEN_PASSWORD")
        if (sc.properties.getAs<Boolean>("publish.maven") && mavenUsername != null && mavenPassword != null) maven(sc.properties["publish.maven_url"]) {
            name = "Maven"
            credentials {
                username = mavenUsername
                password = mavenPassword
            }
        }
    }

    publications {
        register<MavenPublication>("maven") {
            groupId = sc.properties["mod.group"]
            artifactId = "${sc.properties["mod.id"]}-neoforge"
            from(components["java"])
        }
    }
}
