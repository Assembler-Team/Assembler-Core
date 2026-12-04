// The text breathes between visible and faint. LOWEST is the faintest opacity
#ifndef LOWEST
#define LOWEST 0.15
#endif
#ifndef SPEED
#define SPEED 0.5
#endif
#ifndef SPREAD
#define SPREAD 0.04
#endif

void colorGlyph(inout Glyph glyph, inout vec4 color) {
    float wave = 0.5 + 0.5 * sin((glyph.time * SPEED - glyph.index * SPREAD) * 6.2831853);
    color.a *= mix(LOWEST, 1.0, wave);
}
