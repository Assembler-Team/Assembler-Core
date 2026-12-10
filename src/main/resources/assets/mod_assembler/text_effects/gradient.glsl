// Two colors flowing into each other. SPAN in font pixels covers both ways
#define FROM rgbColor(255, 214, 102)
#define TO rgbColor(255, 94, 148)
#define SPAN 96.0
#define SPEED 0.3

void colorGlyph(inout Glyph glyph, inout vec4 color) {
    float way = abs(fract(glyph.column / SPAN - glyph.time * SPEED) * 2.0 - 1.0);
    paint(glyph, color, mix(FROM, TO, smoothstep(0.0, 1.0, way)));
}
