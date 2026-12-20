// The text goes on and off. SPEED in blinks per second
#define SPEED 1.2

void colorGlyph(inout Glyph glyph, inout vec4 color) {
    if (fract(glyph.time * SPEED) >= 0.5) color.a = 0.0;
}
