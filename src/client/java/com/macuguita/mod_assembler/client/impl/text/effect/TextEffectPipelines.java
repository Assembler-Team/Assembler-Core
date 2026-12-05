package com.macuguita.mod_assembler.client.impl.text.effect;

//? if >=26.1 {
/*import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.macuguita.mod_assembler.client.api.render.ImGuiTextEffect;
import com.macuguita.mod_assembler.client.impl.ModAssemblerConstants;
import com.macuguita.mod_assembler.client.mixin.RenderTypeInvoker;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.shaders.ShaderType;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.logging.LogUtils;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Util;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.Nullable;
import org.lwjgl.system.MemoryStack;
import org.slf4j.Logger;

/^*
 * Makes the render pipelines of text effects, which 26.1 draws text with. Render thread only.
 *
 * <pre>
 * for each combination of effects, for screens or the world, and kind of font, once:
 *     put the library's GLSL and the effect files into the shader templates
 *     compile them into a pipeline
 * once a frame: write the time into a uniform buffer, which is bound along with Minecraft's own
 * </pre>
 ^/
@ApiStatus.Internal
public final class TextEffectPipelines {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String UNIFORM = "EffectInfo";
    private static final int UNIFORM_SIZE = 16;
    private static final String INCLUDES = "//!includes";
    // The time of effects starts over after this long, before it loses precision
    private static final long TIME_SPAN_MILLIS = 3_600_000L;

    // The textures of Minecraft's text render types, which do not tell them themselves
    private static final Map<RenderType, ResourceLocation> TEXTURES = new IdentityHashMap<>();
    private static final Map<RenderType, Boolean> INTENSITY = new IdentityHashMap<>();
    private static final Map<Program, Optional<RenderPipeline>> PIPELINES = new HashMap<>();
    private static final Map<Use, RenderType> TYPES = new HashMap<>();
    @Nullable
    private static GpuBuffer time;
    private static int made;

    private TextEffectPipelines() {}

    private record Program(List<ImGuiTextEffect> effects, boolean screen, boolean intensity) {}

    private record Use(RenderType base, List<ImGuiTextEffect> effects) {}

    public static void register(RenderType type, ResourceLocation texture, boolean intensity) {
        TEXTURES.put(type, texture);
        INTENSITY.put(type, intensity);
    }

    // The type itself if the effects cannot be compiled
    public static RenderType renderType(RenderType base, List<ImGuiTextEffect> effects) {
        ResourceLocation texture = TEXTURES.get(base);

        if (texture == null) return base;

        Use use = new Use(base, effects);
        RenderType type = TYPES.get(use);

        if (type != null) return type;

        type = pipeline(new Program(effects, false, INTENSITY.get(base)))
                .map(pipeline -> RenderTypeInvoker.mod_assembler$create("mod_assembler_text_effect",
                        RenderSetup.builder(pipeline)
                                .withTexture("Sampler0", texture)
                                .useLightmap()
                                .createRenderSetup()))
                .orElse(base);
        TYPES.put(use, type);

        return type;
    }

    // For the text of screens, which is not drawn through render types
    public static RenderPipeline screenPipeline(RenderPipeline base, List<ImGuiTextEffect> effects) {
        return pipeline(new Program(effects, true, base == RenderPipelines.GUI_TEXT_INTENSITY)).orElse(base);
    }

    // Outside of render passes, which buffers cannot be written in
    public static void updateTime() {
        if (time == null) return;

        try (MemoryStack stack = MemoryStack.stackPush()) {
            ByteBuffer data = Std140Builder.onStack(stack, UNIFORM_SIZE)
                    .putFloat(Util.getMillis() % TIME_SPAN_MILLIS / 1000.0F)
                    .get();
            RenderSystem.getDevice().createCommandEncoder().writeToBuffer(time.slice(), data);
        }
    }

    public static void bind(RenderPass pass) {
        if (time != null) pass.setUniform(UNIFORM, time);
    }

    // Resources have reloaded, which also drops compiled pipelines
    public static void clear() {
        PIPELINES.clear();
        TYPES.clear();
    }

    private static Optional<RenderPipeline> pipeline(Program program) {
        Optional<RenderPipeline> pipeline = PIPELINES.get(program);

        if (pipeline == null) {
            pipeline = compile(program);
            PIPELINES.put(program, pipeline);
        }

        return pipeline;
    }

    private static Optional<RenderPipeline> compile(Program program) {
        GpuDevice device = RenderSystem.getDevice();

        if (time == null) {
            time = device.createBuffer(() -> "Text effect time", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST,
                    UNIFORM_SIZE);
            updateTime();
        }

        ResourceLocation name = ResourceLocation.fromNamespaceAndPath(ModAssemblerConstants.MOD_ID, "text_effect/" + made++);
        RenderPipeline.Builder builder = RenderPipeline.builder()
                .withLocation(name)
                .withVertexShader(name)
                .withFragmentShader(name)
                .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
                .withUniform("Projection", UniformType.UNIFORM_BUFFER)
                .withUniform("Fog", UniformType.UNIFORM_BUFFER)
                .withUniform(UNIFORM, UniformType.UNIFORM_BUFFER)
                .withSampler("Sampler0")
                .withSampler("Sampler2")
                .withVertexFormat(DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP, VertexFormat.Mode.QUADS)
                .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT));

        // Screens are drawn in order, without depth
        if (program.screen()) {
            builder.withDepthStencilState(Optional.empty());
        } else {
            builder.withDepthStencilState(DepthStencilState.DEFAULT);
        }

        RenderPipeline pipeline = builder.build();

        try {
            String code = TextEffectSources.code(program.effects(), "#define SHADOW_PASS (shadowFlag > 0.5)\n",
                    program.intensity());
            String vertex = template("text.vsh", include("projection") + include("dynamictransforms") + include("fog"));
            String fragment = template("text.fsh", include("dynamictransforms") + include("fog"))
                    .replace(TextEffectSources.MARKER, code);

            if (device.precompilePipeline(pipeline, (id, type) -> type == ShaderType.VERTEX ? vertex : fragment)
                    .isValid()) {
                return Optional.of(pipeline);
            }

            LOGGER.error("Failed to compile the shader of the text effects {}", program.effects());
        } catch (IOException e) {
            LOGGER.error("Failed to make the shader of the text effects {}", program.effects(), e);
        }

        return Optional.empty();
    }

    private static String template(String file, String includes) throws IOException {
        return TextEffectSources.read(TextEffectSources.library(file))
                .replace("#version 150", "#version 330\n#define PIPELINE")
                .replace(INCLUDES, includes);
    }

    // Sources handed to the device are not searched for imports, so Minecraft's are put in here
    private static String include(String name) throws IOException {
        return TextEffectSources.read(ResourceLocation.fromNamespaceAndPath("minecraft", "shaders/include/" + name + ".glsl"))
                .replaceFirst("#version [0-9]+", "") + "\n";
    }
}
*///?}
