// Letters ride a wave. HEIGHT in font pixels, SPEED in waves per second, SPREAD between letters
#define HEIGHT 1.0
#define SPEED 3.0
#define SPREAD 0.11

void shapeGlyph(inout Glyph glyph) {
    glyph.at.y -= sin((glyph.time * SPEED - glyph.index * SPREAD) * 6.2831853) * HEIGHT;
}
