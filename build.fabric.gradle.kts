import me.modmuss50.mpp.ReleaseType
import dev.kikugie.stonecutter.controller.task.StonecutterTaskMutexService

plugins {
    // This plugin applies the correct loom variant based on the Minecraft version
    id("dev.kikugie.loom-back-compat")
    id("me.modmuss50.mod-publish-plugin")
    `maven-publish`
    `java-library`
    alias(ft.plugins.default)
}

// DO NOT set group = ...!
version = "${sc.properties["mod.version"]}+${sc.current.version}"
base.archivesName = "${sc.properties["mod.id"]}-fabric"

val requiredJava: JavaVersion = when {
    sc.current.parsed >= "26.1" -> JavaVersion.VERSION_25
    sc.current.parsed >= "1.20.5" -> JavaVersion.VERSION_21
    sc.current.parsed >= "1.18" -> JavaVersion.VERSION_17
    sc.current.parsed >= "1.17" -> JavaVersion.VERSION_16
    else -> JavaVersion.VERSION_1_8
}

// This can be used for publishing on Modrinth and Curseforge
val compatibleVersions: List<String> = sc.properties.rawOrNull("mod", "mc_releases")
    ?.asList().orEmpty().map { it.toString() }

// Demos of the library, run with `runTestmodClient`. Never part of the published jar.
val testmod: SourceSet = sourceSets.create("testmod")

// The class tweaker names the mappings it is written in, which Loom calls "named" before 26.1
val namespace: String = if (sc.current.parsed < "26.1") "named" else "official"

val classTweaker: File = layout.buildDirectory.file("classtweaker/assembler_core.classtweaker").get().asFile.apply {
    val source = rootProject.layout.projectDirectory.file("src/main/resources/assembler_core.classtweaker")
    parentFile.mkdirs()
    writeText(providers.fileContents(source).asText.get().replace("classTweaker v1 official", "classTweaker v1 $namespace"))
}

loom {
    // Separates client-only code into a dedicated `client` source set
    splitEnvironmentSourceSets()
    mods {
        register(sc.properties["mod.id"]) {
            sourceSet(sourceSets.main.get())
            sourceSet(sourceSets.getByName("client"))
        }
        register("${sc.properties["mod.id"]}_testmod") {
            sourceSet(testmod)
        }
    }
    fabricModJsonPath = rootProject.file("src/main/resources/fabric.mod.json") // Useful for interface injection
    accessWidenerPath = classTweaker

    decompilerOptions.named("vineflower") {
        options.put("mark-corresponding-synthetics", "1") // Adds names to lambdas - useful for mixins
    }

    runConfigs.register("testmodClient") {
        client()
        displayName.set("Test Mod Client")
        sourceSet.set(testmod.name)
    }

    // Nothing of the test mod runs on a server
    runConfigs.removeIf { it.name == "server" }

    runConfigs.all {
        preferGradleTask = true
        generateRunConfig = true
        runDirectory = rootProject.file("run") // Shares the run directory between versions
        jvmArguments.add("-Dmixin.debug.export=true") // Exports transformed classes for debugging
    }
}

testmod.compileClasspath += sourceSets.main.get().output + sourceSets.getByName("client").output +
        sourceSets.getByName("client").compileClasspath
testmod.runtimeClasspath += sourceSets.main.get().output + sourceSets.getByName("client").output +
        sourceSets.getByName("client").runtimeClasspath

// Versions before 26.1 need a configuration that remaps the mods the test mod depends on
if (sc.current.parsed < "26.1") loom.createRemapConfigurations(testmod)

fletchingTable {
    // Registers classes annotated with `@Mixin` in the mixin config
    mixins.configure("main") {
        mixin("assembler_core.mixins.json")
    }
    mixins.configure("client") {
        mixin("assembler_core.client.mixins.json") { env("CLIENT") }
    }
}

dependencies {
    // Bundled in the mod jar. Not transitive, as Minecraft already provides what these need.
    fun bundle(notation: String) {
        api(notation) { isTransitive = false }
        include(notation) { isTransitive = false }
    }

    // Differs from the project's version while that of Minecraft is not out yet
    val minecraftVersion = sc.properties.rawOrNull("deps", "minecraft")?.toString() ?: sc.current.version
    minecraft("com.mojang:minecraft:$minecraftVersion")
    // Applies Mojang Mappings on obfuscated versions
    loomx.applyMojangMappings()

    // Use `mod{dependency type}` even on 26.1+ - loom-back-compat converts them
    modImplementation("net.fabricmc:fabric-loader:${sc.properties["deps.fabric_loader"]}")

    // The Fabric API module that makes the textures and fonts of a mod load, which the library has
    modImplementation(fabricApi.module("fabric-resource-loader-v0", sc.properties["deps.fabric_api"]))

    val modmenu = "com.terraformersmc:modmenu:${sc.properties["deps.modmenu"]}"
    val testmodModImplementation = if (sc.current.parsed < "26.1") "modTestmodImplementation" else "testmodImplementation"
    testmodModImplementation(fabricApi.module("fabric-lifecycle-events-v1", sc.properties["deps.fabric_api"]))
    testmodModImplementation(fabricApi.module(sc.properties["deps.key_api"], sc.properties["deps.fabric_api"]))

    // Mod Menu in the test mod's runs, to try the config screens from it; `runClient` runs without
    testmodModImplementation(modmenu) { isTransitive = false }
    testmodModImplementation(fabricApi.module("fabric-screen-api-v1", sc.properties["deps.fabric_api"]))

    // Mod Menu lists the config screens. Optional, so it is neither bundled nor required
    val clientModCompileOnly = if (sc.current.parsed < "26.1") "modClientCompileOnly" else "clientCompileOnly"
    clientModCompileOnly(modmenu) { isTransitive = false }

    compileOnly("org.jspecify:jspecify:${sc.properties["deps.jspecify"]}")

    // The config library, which mods can also use without this one
    api(project(":assembler-config"))
    include(project(":assembler-config"))

    // Yumi Commons, for events shared between loaders. The foundation library below already bundles it, so it is only
    // bundled here where that library has no build
    listOf("core", "collections", "event").forEach {
        val commons = "dev.yumi.commons:yumi-commons-$it:${sc.properties["deps.yumi_commons"]}"
        if (sc.current.parsed >= "1.21") api(commons) { isTransitive = false } else bundle(commons)
    }

    // Yumi's Minecraft foundation library, which has no build for 1.20.1
    if (sc.current.parsed >= "1.21") {
        val foundation = "dev.yumi.mc.core:yumi-mc-foundation:${sc.properties["deps.yumi_foundation"]}"
        "modApi"(foundation) { isTransitive = false }
        include(foundation) { isTransitive = false }
    }

    // Dear ImGui, relocated so that other mods can bring a copy of their own (see Assembler-Team/assembler-imgui)
    bundle("com.macuguita:assembler-imgui-binding:${sc.properties["deps.imgui"]}")
    // Its GLFW and OpenGL backends. Since 26.4 Minecraft has neither, and Assembler Core brings backends of its own
    if (sc.current.parsed < "26.4") bundle("com.macuguita:assembler-imgui-lwjgl3:${sc.properties["deps.imgui"]}")
    bundle("com.macuguita:assembler-imgui-natives-windows:${sc.properties["deps.imgui"]}")
    bundle("com.macuguita:assembler-imgui-natives-linux:${sc.properties["deps.imgui"]}")
    bundle("com.macuguita:assembler-imgui-natives-macos:${sc.properties["deps.imgui"]}")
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
    withType<ProcessResources>().configureEach {
        val mixinJava = "JAVA_${requiredJava.majorVersion}"
        inputs.property("java", mixinJava)
        filesMatching("*.mixins.json") { expand("java" to mixinJava) }
        exclude("**/.DS_Store")
    }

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

        filesMatching("fabric.mod.json") { expand(props) }
        // A copy of its own, as the configuration cache cannot keep a reference to this script
        val header = "classTweaker v1 $namespace"
        inputs.property("classTweakerHeader", header)
        filesMatching("*.classtweaker") { filter { line: String -> line.replace("classTweaker v1 official", header) } }

        exclude("META-INF/neoforge.mods.toml", "META-INF/mods.toml", "pack.mcmeta")
    }

    named<ProcessResources>("processTestmodResources") {
        val props = mapOf("license" to sc.properties["mod.license"],
            "key_api" to sc.properties["deps.key_api"])
        inputs.properties(props)
        filesMatching("fabric.mod.json") { expand(props) }
        exclude("META-INF/**", "pack.mcmeta")
    }

    register<Copy>("buildAndCollect") {
        group = "build"
        // Compiles the test mod too, so that `buildAll` notices when it breaks
        dependsOn(testmod.classesTaskName)
        description = "Builds mod jars and copies results to `build/libs/{mod version}/`"

        inputs.property("version", sc.properties["mod.version"])
        // loomx.mod(Sources)Jar returns the jar task for the applied loom variant
        from(loomx.modJar.flatMap { it.archiveFile }, loomx.modSourcesJar.flatMap { it.archiveFile })
        into(rootProject.layout.buildDirectory.file("libs/${sc.properties["mod.version"]}"))
    }

    // publish config stuff too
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
    file = loomx.modJar.flatMap { it.archiveFile }
    additionalFiles.from(loomx.modSourcesJar.flatMap { it.archiveFile })
    displayName = "${sc.properties["mod.name"]} Fabric ${sc.properties["mod.version"]} for ${sc.current.version}"
    changelog = providers.fileContents(rootProject.layout.projectDirectory.file("CHANGELOG-latest.md")).asText
    modLoaders.add("fabric")

    if (publishMr) modrinth {
        projectId = sc.properties["publish.modrinth_id"]
        accessToken = modrinthToken
        minecraftVersions.addAll(compatibleVersions)
        requires("fabric-api")
        optional("modmenu")
    }

    if (publishCf) curseforge {
        projectId = sc.properties["publish.curseforge_id"]
        accessToken = curseforgeToken
        minecraftVersions.addAll(compatibleVersions)
        requires("fabric-api")
        optional("modmenu")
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
            artifactId = "${sc.properties["mod.id"]}-fabric"
            from(components["java"])
        }
    }
}
