// What text effects can use. An effect file defines either or both of
//
//     void shapeGlyph(inout Glyph glyph)                    moves or distorts the letter, by changing glyph.at
//     void colorGlyph(inout Glyph glyph, inout vec4 color)  changes the color of the pixel
//
// The shapes of all effects of a text apply before any of their colors, each in the order of the effects.

struct Glyph {
    vec2 at;      // the point of the letter shown by this pixel, in font pixels from its top left corner
    vec2 size;    // the size of the letter in font pixels
    float index;  // the place of the letter among those drawn together
    float column; // the horizontal position of this pixel, in font pixels
    float time;   // in seconds
    bool shadow;  // whether the shadow of the text is being drawn
    vec4 tint;    // the color of the text
    vec4 uv;      // where the letter is in the font texture: left, top, right, bottom
};

// The letter at a point, transparent outside of it
vec4 glyphTexel(Glyph glyph, vec2 at) {
    if (any(lessThanEqual(glyph.size, vec2(0.0)))
            || !(at.x >= 0.0 && at.y >= 0.0 && at.x < glyph.size.x && at.y < glyph.size.y)) {
        return vec4(0.0);
    }

    return sampleFont(mix(glyph.uv.xy, glyph.uv.zw, at / glyph.size));
}

float coverage(Glyph glyph, vec2 at) {
    return glyphTexel(glyph, at).a;
}

// How much of the letter lies at a distance around this pixel, in the eight directions: the most of any
float coverageAround(Glyph glyph, float distance) {
    float most = 0.0;

    for (int x = -1; x <= 1; x++) {
        for (int y = -1; y <= 1; y++) {
            if (x != 0 || y != 0) most = max(most, coverage(glyph, glyph.at + vec2(x, y) * distance));
        }
    }

    return most;
}

// Replaces the color of the text, darkened as Minecraft darkens shadows
void paint(Glyph glyph, inout vec4 color, vec3 rgb) {
    color.rgb = glyph.shadow ? rgb * 0.25 : rgb;
}

// A number from 0 to 1 that looks random, and is the same for the same input
float scatter(vec2 seed) {
    uvec2 bits = uvec2(ivec2(floor(seed)) + 32768);
    uint mixed = bits.x * 1664525u + bits.y * 1013904223u;
    mixed ^= mixed >> 13u;
    mixed *= 2246822519u;
    mixed ^= mixed >> 16u;

    return float(mixed & 65535u) / 65535.0;
}

// The saturated color of a hue, which goes around once from 0 to 1
vec3 hueColor(float hue) {
    return clamp(abs(fract(hue + vec3(0.0, 2.0, 1.0) / 3.0) * 6.0 - 3.0) - 1.0, 0.0, 1.0);
}

vec3 rgbColor(int red, int green, int blue) {
    return vec3(red, green, blue) / 255.0;
}
