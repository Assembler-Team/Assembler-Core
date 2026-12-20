package com.macuguita.assembler_core.client.impl.text.effect;

//? if >=26.1 {
/*import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

import com.macuguita.assembler_core.api.text.TextEffect;
import com.macuguita.assembler_core.client.mixin.RenderTypeAccessor;
import com.macuguita.assembler_core.impl.AssemblerCoreConstants;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.shaders.ShaderType;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.logging.LogUtils;
import net.minecraft.client.gui.font.GlyphRenderTypes;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Util;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.Nullable;
import org.lwjgl.system.MemoryStack;
import org.slf4j.Logger;
//? if >=26.4 {
/^import java.util.IdentityHashMap;

import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPassLayout;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPassLayouts;
^///?} else {
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderPipelines;
//?}

/^*
 * Makes the render pipelines of text effects, which text is drawn with since 26.1. Render thread only.
 *
 * <pre>
 * for each combination of effects, place text is drawn in, and kind of font, once:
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
    private static final int MAX_PROGRAMS = 256;

    // The textures of Minecraft's text render types, which do not tell them themselves
    private static final Map<RenderType, Font> FONTS = new WeakHashMap<>();
    private static final Map<Program, Optional<RenderPipeline>> PIPELINES = new HashMap<>();
    private static final Map<Use, RenderType> TYPES = new HashMap<>();
    @Nullable
    private static GpuBuffer time;
    private static int made;
    //? if >=26.4 {
    /^// Minecraft asks for the sources of a pipeline whenever it compiles it, which is whenever it first draws with it
    private static final Map<ResourceLocation, Sources> SOURCES = new HashMap<>();
    private static final Map<RenderPipeline, GuiPipeline> SCREEN_PIPELINES = new IdentityHashMap<>();

    private record Sources(String vertex, String fragment) {}
    ^///?}

    private TextEffectPipelines() {}

    // Where text is drawn, which each need depth handled their own way
    private enum Place { SCREEN, WORLD, SEE_THROUGH, POLYGON_OFFSET }

    private record Font(ResourceLocation texture, TextEffectSources.FontKind fontKind, Place place) {}

    private record Program(List<TextEffect> effects, Place place, TextEffectSources.FontKind fontKind) {}

    private record Use(RenderType base, List<TextEffect> effects) {}

    public static void registerIntensity(GlyphRenderTypes types, ResourceLocation texture) {
        register(types, texture, TextEffectSources.FontKind.INTENSITY);
    }

    public static void registerColor(GlyphRenderTypes types, ResourceLocation texture) {
        register(types, texture, TextEffectSources.FontKind.COLOR);
    }

    private static void register(GlyphRenderTypes types, ResourceLocation texture,
            TextEffectSources.FontKind fontKind) {
        FONTS.put(types.normal(), new Font(texture, fontKind, Place.WORLD));
        FONTS.put(types.seeThrough(), new Font(texture, fontKind, Place.SEE_THROUGH));
        FONTS.put(types.polygonOffset(), new Font(texture, fontKind, Place.POLYGON_OFFSET));
    }

    // The type itself if the effects cannot be compiled
    public static RenderType renderType(RenderType base, List<TextEffect> effects) {
        Font font = FONTS.get(base);

        if (font == null) return base;

        Use use = new Use(base, effects);
        RenderType type = TYPES.get(use);

        if (type != null) return type;

        type = pipeline(new Program(effects, font.place(), font.fontKind()))
                .map(pipeline -> RenderTypeAccessor.assembler_core$create("assembler_core_text_effect",
                        RenderSetup.builder(pipeline)
                                .withTexture("Sampler0", font.texture())
                                .useLightmap()
                                .createRenderSetup()))
                .orElse(base);
        TYPES.put(use, type);

        return type;
    }

    // For the text of screens, which is not drawn through render types
    //? if >=26.4 {
    /^public static GuiPipeline screenPipeline(GuiPipeline base, List<TextEffect> effects) {
        TextEffectSources.FontKind fontKind = base == GuiPipeline.TEXT_GRAYSCALE
                ? TextEffectSources.FontKind.INTENSITY
                : TextEffectSources.FontKind.COLOR;

        return pipeline(new Program(effects, Place.SCREEN, fontKind))
                .map(pipeline -> SCREEN_PIPELINES.computeIfAbsent(pipeline, made -> GuiPipeline.of(() -> made)))
                .orElse(base);
    }

    // The source of a shader of effects, or empty for any other shader
    public static Optional<String> source(ResourceLocation id, ShaderType type) {
        Sources sources = SOURCES.get(id);

        if (sources == null) return Optional.empty();

        return Optional.of(type == ShaderType.VERTEX ? sources.vertex() : sources.fragment());
    }
    ^///?} else {
    public static RenderPipeline screenPipeline(RenderPipeline base, List<TextEffect> effects) {
        TextEffectSources.FontKind fontKind = base == RenderPipelines.GUI_TEXT_INTENSITY
                ? TextEffectSources.FontKind.INTENSITY
                : TextEffectSources.FontKind.COLOR;

        return pipeline(new Program(effects, Place.SCREEN, fontKind))
                .orElse(base);
    }
    //?}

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
        //? if >=26.4 {
        /^SOURCES.clear();
        SCREEN_PIPELINES.clear();
        ^///?}
    }

    public static void close() {
        clear();
        FONTS.clear();

        if (time != null) {
            time.close();
            time = null;
        }
    }

    private static Optional<RenderPipeline> pipeline(Program program) {
        Optional<RenderPipeline> pipeline = PIPELINES.get(program);

        if (pipeline == null) {
            if (PIPELINES.size() >= MAX_PROGRAMS) {
                LOGGER.warn("Reached text effect pipeline cache limit ({}); skipping {}", MAX_PROGRAMS,
                        program.effects());

                return Optional.empty();
            }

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

        ResourceLocation name = ResourceLocation.fromNamespaceAndPath(AssemblerCoreConstants.MOD_ID, "text_effect/" + made++);
        RenderPipeline.Builder builder = RenderPipeline.builder()
                .withLocation(name)
                .withVertexShader(name)
                .withFragmentShader(name)
                //? if >=26.4 {
                /^.withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
                .withBindGroupLayout(BindGroupLayouts.PROJECTION)
                .withBindGroupLayout(BindGroupLayouts.FOG)
                .withBindGroupLayout(BindGroupLayouts.SAMPLER0_SAMPLER2)
                .withBindGroupLayout(BindGroupLayout.builder()
                        .withUniform(UNIFORM, UniformType.UNIFORM_BUFFER)
                        .build())
                .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP)
                .withPrimitiveTopology(PrimitiveTopology.QUADS)
                ^///?} else {
                .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
                .withUniform("Projection", UniformType.UNIFORM_BUFFER)
                .withUniform("Fog", UniformType.UNIFORM_BUFFER)
                .withUniform(UNIFORM, UniformType.UNIFORM_BUFFER)
                .withSampler("Sampler0")
                .withSampler("Sampler2")
                .withVertexFormat(DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP, VertexFormat.Mode.QUADS)
                //?}
                .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT));

        // As Minecraft's own text pipelines do
        switch (program.place()) {
            // Screens are drawn in order, without depth
            case SCREEN, SEE_THROUGH -> builder.withDepthStencilState(Optional.empty());
            case WORLD -> builder.withDepthStencilState(DepthStencilState.DEFAULT);
            //? if >=26.4 {
            /^case POLYGON_OFFSET -> builder.withDepthStencilState(
                    new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, true, 1.0F, 10.0F));
            ^///?} else {
            case POLYGON_OFFSET -> builder.withDepthStencilState(
                    new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, true, -1.0F, -10.0F));
            //?}
        }

        RenderPipeline pipeline = builder.build();

        try {
            String code = TextEffectSources.code(program.effects(), "#define SHADOW_PASS (shadowFlag > 0.5)\n",
                    program.fontKind());
            // See-through text is not darkened by the light around it
            String light = program.place() == Place.SEE_THROUGH ? "#define FULL_BRIGHT\n" : "";
            String vertex = template("text.vsh",
                    light + include("projection") + include("dynamictransforms") + include("fog"));
            String fragment = template("text.fsh", include("dynamictransforms") + include("fog"))
                    .replace(TextEffectSources.MARKER, code);

            //? if >=26.4 {
            /^SOURCES.put(name, new Sources(vertex, fragment));
            RenderPassLayout layout = program.place() == Place.SCREEN ? RenderPassLayouts.COLOR_ONLY : RenderPassLayouts.COLOR_DEPTH;

            if (RenderSystem.getCompiledPipelineNullable(pipeline, layout.subpass(0)) != null) {
                return Optional.of(pipeline);
            }

            SOURCES.remove(name);
            ^///?} else {
            if (device.precompilePipeline(pipeline, (id, type) -> type == ShaderType.VERTEX ? vertex : fragment)
                    .isValid()) {
                return Optional.of(pipeline);
            }
            //?}

            LOGGER.error("Failed to compile the shader of the text effects {}", program.effects());
        } catch (IOException e) {
            LOGGER.error("Failed to make the shader of the text effects {}", program.effects(), e);
        }

        return Optional.empty();
    }

    private static String template(String file, String includes) throws IOException {
        //? if >=26.4 {
        /^// Compiled for Vulkan, which wants every input and output numbered
        String header = """
                #version 330
                #extension GL_ARB_separate_shader_objects : require
                #define PIPELINE
                #define LOCATIONS""";
        ^///?} else {
        String header = "#version 330\n#define PIPELINE";
        //?}

        return TextEffectSources.read(TextEffectSources.library(file))
                .replaceFirst("#version 150(?: core)?", header)
                .replace(INCLUDES, includes);
    }

    private static String include(String name) throws IOException {
        //? if >=26.4 {
        /^return "#include <minecraft:" + name + ".glsl>\n";
        ^///?} else {
        // Sources handed to the device are not searched for imports, so Minecraft's are put in here
        return TextEffectSources.read(ResourceLocation.fromNamespaceAndPath("minecraft", "shaders/include/" + name + ".glsl"))
                .replaceFirst("#version [0-9]+(?: core)?", "") + "\n";
        //?}
    }
}
*///?}
