// A swell runs through the letters. AMOUNT is how much larger they get
#ifndef AMOUNT
#define AMOUNT 0.35
#endif
#ifndef SPEED
#define SPEED 0.7
#endif
#ifndef SPREAD
#define SPREAD 0.08
#endif

void shapeGlyph(inout Glyph glyph) {
    float swell = max(sin((glyph.time * SPEED - glyph.index * SPREAD) * 6.2831853), 0.0);
    vec2 middle = glyph.size * 0.5;
    glyph.at = middle + (glyph.at - middle) / (1.0 + swell * swell * AMOUNT);
}
