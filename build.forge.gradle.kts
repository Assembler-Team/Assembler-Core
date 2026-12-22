import me.modmuss50.mpp.ReleaseType
import dev.kikugie.stonecutter.controller.task.StonecutterTaskMutexService

plugins {
    id("net.neoforged.moddev.legacyforge")
    id("me.modmuss50.mod-publish-plugin")
    `maven-publish`
    `java-library`
    alias(ft.plugins.default)
    alias(ft.plugins.neoforge)
}

// DO NOT set group = ...!
version = "${sc.properties["mod.version"]}+${sc.current.version}"
base.archivesName = "${sc.properties["mod.id"]}-forge"

val requiredJava: JavaVersion = when {
    sc.current.parsed >= "1.18" -> JavaVersion.VERSION_17
    else -> JavaVersion.VERSION_16
}

// This can be used for publishing on Modrinth and Curseforge
val compatibleVersions: List<String> = sc.properties.rawOrNull("mod", "mc_releases")
    ?.asList().orEmpty().map { it.toString() }

dependencies {
    annotationProcessor("org.spongepowered:mixin:${sc.properties["deps.mixin"]}:processor")
    compileOnly(annotationProcessor("io.github.llamalad7:mixinextras-common:${sc.properties["deps.mixinextras"]}")!!)
    implementation("io.github.llamalad7:mixinextras-forge:${sc.properties["deps.mixinextras"]}")
    jarJar("io.github.llamalad7:mixinextras-forge:${sc.properties["deps.mixinextras"]}:slim")
}

// Adds the `client` source set used by Fabric to the main sources.
// Forge doesn't support split sources, so this option only mimics them, and relies on Fabric to verify the code.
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

legacyForge {
    enable {
        forgeVersion = sc.properties["deps.forge_loader"]
    }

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

// LegacyForge's reobfuscated variants, which are the ones published, list no dependencies of their own, so the mods
// depending on this one would have to repeat every library
val publishedApi = configurations.dependencyScope("publishedApi")
configurations.named("reobfApiElements") { extendsFrom(publishedApi.get()) }
configurations.named("reobfRuntimeElements") { extendsFrom(publishedApi.get()) }

// Declared after the loader block, which creates `additionalRuntimeClasspath`
dependencies {
    // Bundled in the mod jar. Not transitive, as Minecraft already provides what these need.
    fun bundle(notation: String) {
        api(notation) { isTransitive = false }
        jarJar(notation) { isTransitive = false }
        "publishedApi"(notation) { isTransitive = false }
    }

    fun bundleImGui(notation: String) {
        bundle(notation)
        "additionalRuntimeClasspath"(notation) { isTransitive = false }
    }

    compileOnly("org.jspecify:jspecify:${sc.properties["deps.jspecify"]}")

    // The config library, which mods can also use without this one
    api(project(":assembler-config"))
    jarJar(project(":assembler-config"))
    "publishedApi"(project(":assembler-config"))
    "additionalRuntimeClasspath"(project(":assembler-config"))

    // Yumi Commons, for events shared between loaders
    bundle("dev.yumi.commons:yumi-commons-core:${sc.properties["deps.yumi_commons"]}")
    bundle("dev.yumi.commons:yumi-commons-collections:${sc.properties["deps.yumi_commons"]}")
    bundle("dev.yumi.commons:yumi-commons-event:${sc.properties["deps.yumi_commons"]}")

    // Dear ImGui, relocated so that other mods can bring a copy of their own (see Assembler-Team/assembler-imgui)
    bundleImGui("com.macuguita:assembler-imgui-binding:${sc.properties["deps.imgui"]}")
    bundleImGui("com.macuguita:assembler-imgui-lwjgl3:${sc.properties["deps.imgui"]}")
    bundleImGui("com.macuguita:assembler-imgui-natives-windows:${sc.properties["deps.imgui"]}")
    bundleImGui("com.macuguita:assembler-imgui-natives-linux:${sc.properties["deps.imgui"]}")
    bundleImGui("com.macuguita:assembler-imgui-natives-macos:${sc.properties["deps.imgui"]}")
}

mixin {
    add(sourceSets.main.get(), "assembler_core.refmap.json")
    config("assembler_core.mixins.json")
    config("assembler_core.client.mixins.json")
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

// Fletching Table hands its output to ModDevGradle by itself, but not to the plugin for older Forge
val classTweakers = tasks.named<dev.kikugie.fletching_table.FTAccessTransformerTask>("generateAccessTransformers")

legacyForge {
    accessTransformers.from(classTweakers.flatMap { it.accessTransformerFile })
    interfaceInjectionData.from(classTweakers.flatMap { it.injectionFile })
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

        filesMatching("META-INF/mods.toml") { expand(props) }

        val mixinJava = "JAVA_${requiredJava.majorVersion}"
        inputs.property("java", mixinJava)
        filesMatching("*.mixins.json") {
            expand("java" to mixinJava)
            filter { if (it.trim() == "{") """{ "refmap": "assembler_core.refmap.json",""" else it }
        }

        exclude("fabric.mod.json", "META-INF/neoforge.mods.toml", "*.classtweaker", "**/.DS_Store")
    }

    jar {
        manifest.attributes("MixinConfigs" to "assembler_core.mixins.json,assembler_core.client.mixins.json")
    }

    named("createMinecraftArtifacts") {
        dependsOn("stonecutterGenerate")

        // Forge recompiling multiple versions in parallel can slow down the system
        usesService(StonecutterTaskMutexService.create(gradle, name))
    }

    named<ProcessResources>("processTestmodResources") {
        val props = mapOf("license" to sc.properties["mod.license"])
        inputs.properties(props)
        filesMatching("META-INF/mods.toml") { expand(props) }
        exclude("fabric.mod.json", "META-INF/neoforge.mods.toml", "**/.DS_Store")
    }

    register<Copy>("buildAndCollect") {
        group = "build"
        // Compiles the test mod too, so that `buildAll` notices when it breaks
        dependsOn(testmod.classesTaskName)
        description = "Builds mod jars and copies results to `build/libs/{mod version}/`"

        inputs.property("version", sc.properties["mod.version"])
        from(named<Jar>("reobfJar").flatMap { it.archiveFile }, named<Jar>("sourcesJar").flatMap { it.archiveFile })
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
    file = tasks.named<Jar>("reobfJar").flatMap { it.archiveFile }
    additionalFiles.from(tasks.named<Jar>("sourcesJar").flatMap { it.archiveFile })
    displayName = "${sc.properties["mod.name"]} Forge ${sc.properties["mod.version"]} for ${sc.current.version}"
    changelog = providers.fileContents(rootProject.layout.projectDirectory.file("CHANGELOG-latest.md")).asText
    modLoaders.add("forge")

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
            artifactId = "${sc.properties["mod.id"]}-forge"
            from(components["java"])
        }
    }
}
