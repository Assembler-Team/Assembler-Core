// A line around the letters. WIDTH in font pixels, at most 2
#ifndef OUTLINE_COLOR
#define OUTLINE_COLOR vec3(0.0)
#endif
#ifndef WIDTH
#define WIDTH 1.0
#endif

void colorGlyph(inout Glyph glyph, inout vec4 color) {
    if (color.a > 0.1) return;

    if (coverageAround(glyph, WIDTH) > 0.1) color = vec4(OUTLINE_COLOR, glyph.tint.a);
}
