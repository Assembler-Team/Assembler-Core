// Moving colors of the rainbow. SPAN is the width of one rainbow in font pixels
#define SPAN 72.0
#define SPEED 0.45
#define SATURATION 0.8

void colorGlyph(inout Glyph glyph, inout vec4 color) {
    vec3 shade = mix(vec3(1.0), hueColor(glyph.column / SPAN - glyph.time * SPEED), SATURATION);
    paint(glyph, color, shade);
}
