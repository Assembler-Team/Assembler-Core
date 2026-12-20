// The text breathes between visible and faint. LOWEST is the faintest opacity
#define LOWEST 0.15
#define SPEED 0.5
#define SPREAD 0.04

void colorGlyph(inout Glyph glyph, inout vec4 color) {
    float wave = 0.5 + 0.5 * sin((glyph.time * SPEED - glyph.index * SPREAD) * 6.2831853);
    color.a *= mix(LOWEST, 1.0, wave);
}
