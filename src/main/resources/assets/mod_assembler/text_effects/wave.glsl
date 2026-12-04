// Letters ride a wave. HEIGHT in font pixels, SPEED in waves per second, SPREAD between letters
#ifndef HEIGHT
#define HEIGHT 1.0
#endif
#ifndef SPEED
#define SPEED 0.8
#endif
#ifndef SPREAD
#define SPREAD 0.11
#endif

void shapeGlyph(inout Glyph glyph) {
    glyph.at.y -= sin((glyph.time * SPEED - glyph.index * SPREAD) * 6.2831853) * HEIGHT;
}
