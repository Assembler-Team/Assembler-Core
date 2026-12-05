package com.macuguita.mod_assembler.client.impl.text.effect;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.SortedMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.macuguita.mod_assembler.api.text.TextEffect;
import com.macuguita.mod_assembler.impl.ModAssemblerConstants;
import com.macuguita.mod_assembler.impl.text.effect.TextEffectImpl;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import org.jetbrains.annotations.ApiStatus;

/**
 * Puts the GLSL of text effects together from the library's file and the effect files.
 */
@ApiStatus.Internal
final class TextEffectSources {
    // Where the shader templates take the effects
    static final String MARKER = "//!effects";
    // The functions an effect file may define
    private static final List<String> HOOKS = List.of("shapeGlyph", "colorGlyph");
    private static final Set<String> PROTECTED_MACROS = Set.of(
            "SHADOW_PASS", "PIPELINE", "LOCATIONS", "FULL_BRIGHT", "PI", "TAU", "shapeGlyph", "colorGlyph");
    // Written with brackets, as Stonecutter comments code out for some versions
    private static final Pattern COMMENTS = Pattern.compile("//[^\\n]*|/[*].*?[*]/", Pattern.DOTALL);
    private static final Pattern DEFINE = Pattern.compile("^#\\s*define\\s+([A-Za-z_][A-Za-z0-9_]*)");

    enum FontKind { COLOR, INTENSITY }

    private TextEffectSources() {}

    // The declarations say how the shader learns whether it draws a shadow
    static String code(List<TextEffect> effects, String declarations, FontKind fontKind) throws IOException {
        StringBuilder code = new StringBuilder()
                .append(declarations)
                .append("vec4 sampleFont(vec2 uv) {\n    return texture(Sampler0, uv)")
                .append(fontKind == FontKind.INTENSITY ? ".rrrr" : "").append(";\n}\n")
                .append(read(library("library.glsl")));
        StringBuilder shapes = new StringBuilder();
        StringBuilder colors = new StringBuilder();
        int index = 0;

        for (TextEffect effect : effects) {
            TextEffectImpl impl = (TextEffectImpl) effect;
            String source = read(location(impl.id().getNamespace(), "text_effects/" + impl.id().getPath() + ".glsl"));
            String bare = COMMENTS.matcher(source).replaceAll("");
            SortedMap<String, String> macros = impl.macros();
            macros.forEach((macro, value) -> code.append("#define ").append(macro).append(' ')
                    .append(value).append('\n'));

            // Every effect gets names of its own for its functions
            for (String hook : HOOKS) code.append("#define ").append(hook).append(' ').append(hook).append(index)
                    .append('\n');

            code.append(source).append('\n');

            for (String hook : HOOKS) code.append("#undef ").append(hook).append('\n');

            // Neither these values nor the defaults the file set may reach the next one
            macros.keySet().forEach(macro -> code.append("#undef ").append(macro).append('\n'));
            bare.lines()
                    .map(String::strip)
                    .forEach(line -> {
                        Matcher matcher = DEFINE.matcher(line);

                        if (matcher.find()) {
                            String name = matcher.group(1);

                            if (!PROTECTED_MACROS.contains(name)) {
                                code.append("#undef ").append(name).append('\n');
                            }
                        }
                    });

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

    static ResourceLocation library(String file) {
        return location(ModAssemblerConstants.MOD_ID, "shaders/text/" + file);
    }

    private static ResourceLocation location(String namespace, String path) {
        return ResourceLocation.fromNamespaceAndPath(namespace, path);
    }

    static String read(ResourceLocation location) throws IOException {
        Resource resource = Minecraft.getInstance().getResourceManager().getResourceOrThrow(location);

        try (InputStream stream = resource.open()) {
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
