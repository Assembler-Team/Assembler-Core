import me.modmuss50.mpp.ReleaseType

plugins {
    id("net.neoforged.moddev") version "2.0.149" apply false
    id("net.neoforged.moddev.legacyforge") version "2.0.149" apply false
    id("me.modmuss50.mod-publish-plugin") version "2.2.1"
    id("com.macuguita.mod-assembler") version "0.1.0" apply false
    alias(ft.plugins.default) apply false
    id("co.uzzu.dotenv.gradle") version "4.0.0"
}

stonecutter active "1.21.1-fabric"

// See https://stonecutter.kikugie.dev/wiki/config/params
stonecutter parameters {
    val (version, loader) = current.project.split('-', limit = 2)

    // Makes version- and loader-specific properties apply from `stonecutter.properties.toml`
    properties {
        tags(version, loader)
    }

    // Adds constants to Stonecutter comments (i.e. for `//? if fabric {...`)
    constants {
        match(loader, "fabric", "neoforge", "forge")
    }

    replacements {
        // 1.20.1 only has the ResourceLocation constructor
        regex(current.parsed < "1.21") {
            replace(
                "ResourceLocation\\.fromNamespaceAndPath\\(", "new ResourceLocation(",
                "new ResourceLocation\\(", "ResourceLocation.fromNamespaceAndPath("
            )
        }

        // Backported GUI sprite metadata: on 1.20.1, rewrite vanilla FQCNs to our backport classes.
        // Direction matches the `//? if <1.20.2` mask on the files in client/impl/backport.
        string(current.parsed < "1.20.2") {
            replace(
                "net.minecraft.client.resources.metadata.gui.GuiSpriteScaling",
                "com.macuguita.assembler_core.client.impl.backport.GuiSpriteScaling"
            )
            replace(
                "net.minecraft.client.resources.metadata.gui.GuiMetadataSection",
                "com.macuguita.assembler_core.client.impl.backport.GuiMetadataSection"
            )
        }

        string(current.parsed >= "1.21.2") {
            replace(".getPixelRGBA(", ".getPixel(")
            replace(".getTimer()", ".getDeltaTracker()")
        }

        regex(current.parsed >= "1.21.11") {
            replace("\\bResourceLocation\\b", "Identifier", "\\bIdentifier\\b", "ResourceLocation")
        }

        regex(current.parsed >= "26.1") {
            replace("\\bGuiGraphics\\b", "GuiGraphicsExtractor", "\\bGuiGraphicsExtractor\\b", "GuiGraphics")
            replace("\\brenderBackground\\(", "extractBackground(", "\\bextractBackground\\(", "renderBackground(")
        }

        string(current.parsed >= "26.1") {
            replace(
                "net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper",
                "net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper"
            )
            replace("KeyBindingHelper.registerKeyBinding", "KeyMappingHelper.registerKeyMapping")
        }

        regex(current.parsed >= "26.4") {
            replace("(?<!\\.gui)\\.setScreen\\(", ".gui.setScreen(", "\\.gui\\.setScreen\\(", ".setScreen(")
        }

        string(current.parsed >= "26.4") {
            replace(".getOverlay()", ".gui.overlay()")
            replace(".gameRenderer.getLighting()", ".gameRenderer.lighting()")
            replace(".gameRenderer.getFeatureRenderDispatcher()", ".gameRenderer.featureRenderDispatcher()")
            replace("createForIntensityTexture", "createForGrayscaleTexture")
            replace("RenderSetup.builder(", "RenderSetup.nonOitBuilder(")
            replace("InputConstants.Type.KEYSYM", "InputConstants.Type.KEYBOARD")
            // Blaze3D classes moved into RenderPearl in 26.4 (semicolon-terminated to avoid prefix collisions like GpuBufferSlice)
            replace("com.mojang.blaze3d.buffers.GpuBuffer;", "com.mojang.renderpearl.api.buffers.GpuBuffer;")
            replace("com.mojang.blaze3d.systems.RenderPass;", "com.mojang.renderpearl.api.commands.RenderPass;")
            replace("com.mojang.blaze3d.systems.GpuDevice;", "com.mojang.renderpearl.api.device.GpuDevice;")
            replace("com.mojang.blaze3d.pipeline.BlendFunction;", "com.mojang.renderpearl.api.pipeline.BlendFunction;")
            replace("com.mojang.blaze3d.pipeline.ColorTargetState;", "com.mojang.renderpearl.api.pipeline.ColorTargetState;")
            replace("com.mojang.blaze3d.platform.CompareOp;", "com.mojang.renderpearl.api.pipeline.CompareOp;")
            replace("com.mojang.blaze3d.pipeline.DepthStencilState;", "com.mojang.renderpearl.api.pipeline.DepthStencilState;")
            replace("com.mojang.blaze3d.shaders.ShaderType;", "com.mojang.renderpearl.api.pipeline.ShaderType;")
            replace("com.mojang.blaze3d.shaders.UniformType;", "com.mojang.renderpearl.api.pipeline.UniformType;")
            replace("com.mojang.blaze3d.textures.GpuTextureView;", "com.mojang.renderpearl.api.textures.GpuTextureView;")
        }
    }

    swaps["mod_version"] = "\"${sc.properties["mod.version"]}\";"
    swaps["mod_id"] = "\"${sc.properties["mod.id"]}\";"
}

publishMods {
    val token: String? = env.fetchOrNull("GITHUB_TOKEN")
    dryRun = token == null || sc.properties.getAs<Boolean>("publish.dry_run")

    type = ReleaseType.of(sc.properties["publish.status"])
    version = sc.properties["mod.version"]
    displayName = "${sc.properties["mod.name"]} ${sc.properties["mod.version"]}"
    changelog = providers.fileContents(layout.projectDirectory.file("CHANGELOG-latest.md")).asText

    github {
        accessToken = token
        repository = "Assembler-Team/Mod-Assembler"
        commitish = "main"
        tagName = "v${sc.properties["mod.version"]}"
        allowEmptyFiles = true
    }
}

stonecutter tasks {
    order("publishModrinth")
    order("publishCurseforge")
}

// ./gradlew buildAll -> builds every version and copies the jars to build/libs/<mod version>/
if (project == rootProject) {
    tasks.register("buildAll") {
        group = "assembler core"
        description = "Builds the mod for every Minecraft version and loader."
        subprojects.forEach { dependsOn("${it.path}:buildAndCollect") }
    }
}