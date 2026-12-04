// Letters jitter. STRENGTH in font pixels, SPEED in jumps per second
#ifndef STRENGTH
#define STRENGTH 0.7
#endif
#ifndef SPEED
#define SPEED 18.0
#endif

void shapeGlyph(inout Glyph glyph) {
    float step = floor(glyph.time * SPEED);
    vec2 jump = vec2(scatter(vec2(glyph.index, step)), scatter(vec2(step, glyph.index + 71.0)));
    glyph.at += (jump * 2.0 - 1.0) * STRENGTH;
}
