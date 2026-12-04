// Two colors flowing into each other. SPAN in font pixels covers both ways
#ifndef FROM
#define FROM rgbColor(255, 214, 102)
#endif
#ifndef TO
#define TO rgbColor(255, 94, 148)
#endif
#ifndef SPAN
#define SPAN 96.0
#endif
#ifndef SPEED
#define SPEED 0.3
#endif

void colorGlyph(inout Glyph glyph, inout vec4 color) {
    float way = abs(fract(glyph.column / SPAN - glyph.time * SPEED) * 2.0 - 1.0);
    paint(glyph, color, mix(FROM, TO, smoothstep(0.0, 1.0, way)));
}
