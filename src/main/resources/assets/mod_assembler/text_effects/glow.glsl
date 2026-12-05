// A soft pulsing light around the letters, in the color of the text
#ifndef STRENGTH
#define STRENGTH 1.0
#endif
#ifndef SPEED
#define SPEED 3.0
#endif

void colorGlyph(inout Glyph glyph, inout vec4 color) {
    if (color.a > 0.1 || glyph.shadow) return;

    float near = coverageAround(glyph, 0.8);
    float far = coverageAround(glyph, 1.7);
    float pulse = 0.8 + 0.2 * sin(glyph.time * SPEED);
    float light = clamp((near * 0.25 + far * 0.15) * pulse * STRENGTH, 0.0, 1.0);

    if (light > 0.0) color = vec4(glyph.tint.rgb, light * glyph.tint.a);
}
