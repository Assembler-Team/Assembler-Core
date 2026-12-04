// Moving colors of the rainbow. SPAN is the width of one rainbow in font pixels
#ifndef SPAN
#define SPAN 72.0
#endif
#ifndef SPEED
#define SPEED 0.45
#endif
#ifndef SATURATION
#define SATURATION 0.8
#endif

void colorGlyph(inout Glyph glyph, inout vec4 color) {
    vec3 shade = mix(vec3(1.0), hueColor(glyph.column / SPAN - glyph.time * SPEED), SATURATION);
    paint(glyph, color, shade);
}
