// The shadow lies straight below the text

void shapeGlyph(inout Glyph glyph) {
    // Minecraft's shadow is a pixel to the right as well
    if (glyph.shadow) glyph.at.x += 1.0;
}
