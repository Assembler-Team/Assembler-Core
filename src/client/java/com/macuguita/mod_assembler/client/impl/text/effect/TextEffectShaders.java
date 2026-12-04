package com.macuguita.mod_assembler.client.impl.text.effect;

//? if <26.1 {
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

import com.macuguita.mod_assembler.client.api.render.ImGuiTextEffect;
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
    private static final String MARKER = "//!effects";
    private static final int BUFFER_SIZE = 1536;
    // The time of effects starts over after this long, before it loses precision
    private static final long TIME_SPAN_MILLIS = 3_600_000L;
    // Text that changes size gets a render type per size, so they are dropped now and then
    private static final int MAX_TYPES = 256;
    // The functions an effect file may define
    private static final List<String> HOOKS = List.of("shapeGlyph", "colorGlyph");
    // Written with brackets, as Stonecutter comments this file out for newer versions
    private static final Pattern COMMENTS = Pattern.compile("//[^\\n]*|/[*].*?[*]/", Pattern.DOTALL);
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

    private TextEffectShaders() {}

    private record Program(List<ImGuiTextEffect> effects, boolean shadow, boolean intensity) {}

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
    public static RenderType renderType(RenderType base, List<ImGuiTextEffect> effects, boolean shadow, Matrix4f pose) {
        // TrueType fonts keep opacity in the red channel
        Program program = new Program(effects, shadow, base.toString().contains("text_intensity"));
        // Room can only be made around letters of upright text, where a font pixel has a size along each axis
        boolean upright = pose.m00() > 0.0F && pose.m11() > 0.0F && pose.m01() == 0.0F && pose.m10() == 0.0F;
        Use use = new Use(base, program, upright ? pose.m00() : 0.0F, upright ? pose.m11() : 0.0F);
        RenderType type = TYPES.get(use);

        if (type != null) return type;

        Optional<ShaderInstance> shader = SHADERS.get(program);

        if (shader == null) {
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

    private static Optional<ShaderInstance> compile(Program program) {
        // Minecraft keeps programs by name, so a name is never used twice
        String name = "mod_assembler_text_effect_" + made++;

        try {
            String code = effectCode(program);
            Map<String, String> files = Map.of(
                    name + ".json", String.format(JSON, name),
                    name + ".vsh", read(library("text.vsh")),
                    name + ".fsh", read(library("text.fsh")).replace(MARKER, code));
            ResourceProvider real = Minecraft.getInstance().getResourceManager();
            Resource any = real.getResourceOrThrow(library("text.vsh"));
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

    private static String effectCode(Program program) throws IOException {
        StringBuilder code = new StringBuilder()
                .append("const bool SHADOW_PASS = ").append(program.shadow()).append(";\n")
                .append("vec4 sampleFont(vec2 uv) {\n    return texture(Sampler0, uv)")
                .append(program.intensity() ? ".rrrr" : "").append(";\n}\n")
                .append(read(library("library.glsl")));
        StringBuilder shapes = new StringBuilder();
        StringBuilder colors = new StringBuilder();
        int index = 0;

        for (ImGuiTextEffect effect : program.effects()) {
            ImGuiTextEffectImpl impl = (ImGuiTextEffectImpl) effect;
            String source = read(location(impl.id().getNamespace(), "text_effects/" + impl.id().getPath() + ".glsl"));
            String bare = COMMENTS.matcher(source).replaceAll("");
            impl.macros().forEach((macro, value) -> code.append("#define ").append(macro).append(' ')
                    .append(value).append('\n'));

            // Every effect gets names of its own for its functions
            for (String hook : HOOKS) code.append("#define ").append(hook).append(' ').append(hook).append(index)
                    .append('\n');

            code.append(source).append('\n');

            for (String hook : HOOKS) code.append("#undef ").append(hook).append('\n');

            // Neither these values nor the defaults the file set may reach the next one
            impl.macros().keySet().forEach(macro -> code.append("#undef ").append(macro).append('\n'));
            bare.lines()
                    .map(String::strip)
                    .filter(line -> line.startsWith("#define "))
                    .forEach(line -> code.append("#undef ").append(line.split("[\\s(]+")[1]).append('\n'));

            if (defines(bare, "shapeGlyph")) {
                shapes.append("    shapeGlyph").append(index).append("(glyph);\n");
            }

            if (defines(bare, "colorGlyph")) {
                colors.append("    colorGlyph").append(index).append("(glyph, color);\n");
            }

            index++;
        }

        return code.append("void shapeEffects(inout Glyph glyph) {\n").append(shapes).append("}\n")
                .append("void colorEffects(inout Glyph glyph, inout vec4 color) {\n").append(colors).append("}\n")
                .toString();
    }

    private static boolean defines(String source, String function) {
        return Pattern.compile("\\bvoid\\s+" + function + "\\s*\\(").matcher(source).find();
    }

    private static ResourceLocation library(String file) {
        return location("mod_assembler", "shaders/text/" + file);
    }

    private static ResourceLocation location(String namespace, String path) {
        return Objects.requireNonNull(ResourceLocation.tryParse(namespace + ":" + path));
    }

    private static String read(ResourceLocation location) throws IOException {
        Resource resource = Minecraft.getInstance().getResourceManager().getResourceOrThrow(location);

        try (InputStream stream = resource.open()) {
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
//?}
