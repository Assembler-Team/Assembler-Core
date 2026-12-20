package com.macuguita.assembler_core.client.impl.text.effect;

//? if >=26.1 {
/*import org.joml.Matrix4fc;
import org.jetbrains.annotations.ApiStatus;

// What the pipelines of effects read from UV2 besides the light: whether the vertex belongs to a shadow, which corner of
// its glyph it is, the place of the glyph in the line, and the size of a font pixel
@ApiStatus.Internal
public final class TextEffectVertices {
    // Set while a glyph with effects is drawn, as other glyphs have to keep their light as it is
    private static boolean marking;

    public enum Pass { GLYPH, SHADOW }

    private TextEffectVertices() {}

    public static void beginMarking() {
        marking = true;
    }

    public static void endMarking() {
        marking = false;
    }

    public static int light(int light, float x, Matrix4fc pose, Pass pass) {
        if (!marking) return light;

        boolean upright = pose.m00() > 0.0F && pose.m11() > 0.0F
                && pose.m01() == 0.0F && pose.m10() == 0.0F
                && pose.m02() == 0.0F && pose.m12() == 0.0F
                && pose.m20() == 0.0F && pose.m21() == 0.0F;
        int pixel = upright ? Math.min(255, Math.round(pose.m11() * 8.0F)) : 0;
        int place = Math.floorMod((int) Math.floor(x / 3.0F), 256);

        return light & 0x00F000F0 | (pass == Pass.SHADOW ? 1 : 0) | place << 8 | pixel << 24;
    }

    // Shaders cannot tell the corner from the number of a vertex, as since 26.4 quads start at any of them
    public static int corner(int light, int corner) {
        return marking ? light | corner << 1 : light;
    }
}
*///?}
