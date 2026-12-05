package com.macuguita.mod_assembler.client.impl.text.effect;

//? if <26.1 {
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.macuguita.mod_assembler.api.text.TextEffect;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.logging.LogUtils;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceProvider;
import org.jetbrains.annotations.ApiStatus;
import org.joml.Matrix4f;
import org.slf4j.Logger;

/**
 * Makes the shaders of text effects, and the render types that draw glyphs with them. Render thread only.
 *
 * <pre>
 * for each combination of effects, shadow or not, and kind of font, once:
 *     put the library's GLSL and the effect files into the shader templates
 *     compile it as a core shader that only exists in memory
 * for each of Minecraft's text render types drawn with it:
 *     set up that type's state, then swap in the shader
 * </pre>
 */
@ApiStatus.Internal
public final class TextEffectShaders {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int BUFFER_SIZE = 1536;
    // The time of effects starts over after this long, before it loses precision
    private static final long TIME_SPAN_MILLIS = 3_600_000L;
    // Text that changes size gets a render type per size, so they are dropped now and then
    private static final int MAX_TYPES = 256;
    private static final int MAX_SHADERS = 256;
    private static final String JSON = """
            {
                "vertex": "%1$s",
                "fragment": "%1$s",
                "samplers": [{"name": "Sampler0"}, {"name": "Sampler2"}],
                "attributes": ["Position", "Color", "UV0", "UV2"],
                "uniforms": [
                    {"name": "ModelViewMat", "type": "matrix4x4", "count": 16,
                     "values": [1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1]},
                    {"name": "ProjMat", "type": "matrix4x4", "count": 16,
                     "values": [1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1]},
                    {"name": "ColorModulator", "type": "float", "count": 4, "values": [1, 1, 1, 1]},
                    {"name": "FogStart", "type": "float", "count": 1, "values": [0]},
                    {"name": "FogEnd", "type": "float", "count": 1, "values": [1]},
                    {"name": "FogColor", "type": "float", "count": 4, "values": [0, 0, 0, 0]},
                    {"name": "EffectTime", "type": "float", "count": 1, "values": [0]},
                    {"name": "FontPixel", "type": "float", "count": 2, "values": [1, 1]}
                ]
            }
            """;

    private static final Map<Program, Optional<ShaderInstance>> SHADERS = new HashMap<>();
    private static final Map<Use, RenderType> TYPES = new HashMap<>();
    private static int made;

    public enum Pass { GLYPH, SHADOW }

    private TextEffectShaders() {}

    private record Program(List<TextEffect> effects, Pass pass, TextEffectSources.FontKind fontKind) {}

    private record Use(RenderType base, Program program, float pixelWidth, float pixelHeight) {}

    private static final class EffectRenderType extends RenderType {
        private EffectRenderType(RenderType base, ShaderInstance shader, float pixelWidth, float pixelHeight) {
            super("mod_assembler_text_effect", DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP,
                    VertexFormat.Mode.QUADS, BUFFER_SIZE, false, false, () -> {
                        base.setupRenderState();
                        shader.safeGetUniform("EffectTime").set(Util.getMillis() % TIME_SPAN_MILLIS / 1000.0F);
                        shader.safeGetUniform("FontPixel").set(pixelWidth, pixelHeight);
                        RenderSystem.setShader(() -> shader);
                    }, base::clearRenderState);
        }
    }

    // The type itself if the effects cannot be compiled
    public static RenderType renderType(RenderType base, List<TextEffect> effects, Pass pass, Matrix4f pose) {
        // TrueType fonts keep opacity in the red channel
        TextEffectSources.FontKind fontKind = base.toString().contains("text_intensity")
                ? TextEffectSources.FontKind.INTENSITY
                : TextEffectSources.FontKind.COLOR;
        Program program = new Program(effects, pass, fontKind);
        // Room can only be made around letters of upright text, where a font pixel has a size along each axis
        boolean upright = pose.m00() > 0.0F && pose.m11() > 0.0F
                && pose.m01() == 0.0F && pose.m10() == 0.0F
                && pose.m02() == 0.0F && pose.m12() == 0.0F
                && pose.m20() == 0.0F && pose.m21() == 0.0F;
        Use use = new Use(base, program, upright ? pose.m00() : 0.0F, upright ? pose.m11() : 0.0F);
        RenderType type = TYPES.get(use);

        if (type != null) return type;

        Optional<ShaderInstance> shader = SHADERS.get(program);

        if (shader == null) {
            if (SHADERS.size() >= MAX_SHADERS) {
                LOGGER.warn("Reached text effect shader cache limit ({}); skipping {}", MAX_SHADERS, effects);

                return base;
            }

            shader = compile(program);
            SHADERS.put(program, shader);
        }

        if (TYPES.size() >= MAX_TYPES) TYPES.clear();

        type = shader.isPresent()
                ? new EffectRenderType(base, shader.get(), use.pixelWidth(), use.pixelHeight())
                : base;
        TYPES.put(use, type);

        return type;
    }

    // Resource packs may have changed the effects
    public static void clear() {
        SHADERS.values().forEach(shader -> shader.ifPresent(ShaderInstance::close));
        SHADERS.clear();
        TYPES.clear();
    }

    public static void close() {
        clear();
    }

    private static Optional<ShaderInstance> compile(Program program) {
        // Minecraft keeps programs by name, so a name is never used twice
        String name = "mod_assembler_text_effect_" + made++;

        try {
            String code = TextEffectSources.code(program.effects(),
                    "const bool SHADOW_PASS = " + (program.pass() == Pass.SHADOW) + ";\n", program.fontKind());
            Map<String, String> files = Map.of(
                    name + ".json", String.format(JSON, name),
                    name + ".vsh", TextEffectSources.read(TextEffectSources.library("text.vsh")),
                    name + ".fsh", TextEffectSources.read(TextEffectSources.library("text.fsh")).replace(TextEffectSources.MARKER, code));
            ResourceProvider real = Minecraft.getInstance().getResourceManager();
            Resource any = real.getResourceOrThrow(TextEffectSources.library("text.vsh"));
            ResourceProvider provider = location -> {
                String path = location.getPath();
                String content = files.get(path.substring(path.lastIndexOf('/') + 1));

                if (content == null) return real.getResource(location);

                byte[] bytes = content.getBytes(StandardCharsets.UTF_8);

                return Optional.of(new Resource(any.source(), () -> new ByteArrayInputStream(bytes)));
            };

            return Optional.of(new ShaderInstance(provider, name, DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP));
        } catch (IOException e) {
            LOGGER.error("Failed to make the shader of the text effects {}", program.effects(), e);

            return Optional.empty();
        }
    }
}
//?}
