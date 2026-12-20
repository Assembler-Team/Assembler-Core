#version 150

// Where the game may run on Vulkan, inputs and outputs have to be numbered
#ifdef LOCATIONS
#define AT(number) layout(location = number)
#else
#define AT(number)
#endif

#ifdef PIPELINE
//!includes
layout(std140) uniform EffectInfo {
    float EffectTime;
};
AT(9) flat in float shadowFlag;
AT(10) flat in vec2 fontPixel;
AT(7) in float sphericalDistance;
AT(8) in float cylindricalDistance;
#define FontPixel fontPixel
#else
uniform vec4 ColorModulator;
uniform vec2 FontPixel;
uniform float EffectTime;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;
in float cameraDistance;
#endif

uniform sampler2D Sampler0;

const float MARGIN = 2.0;

AT(0) in vec4 vertexColor;
AT(1) in vec4 vertexLight;
AT(2) in vec2 cornerUv;
AT(3) in vec4 topLeft;
AT(4) in vec4 bottomRight;
AT(5) in float column;
AT(6) flat in float glyphIndex;

AT(0) out vec4 fragColor;

//!effects

Glyph readGlyph() {
    float first = max(topLeft.w, 0.000001);
    float second = max(bottomRight.w, 0.000001);
    vec4 uv = vec4(topLeft.xy / first, bottomRight.xy / second);
    vec2 span = uv.zw - uv.xy;
    vec2 safeSpan = vec2(
            abs(span.x) > 0.000001 ? span.x : 0.000001,
            abs(span.y) > 0.000001 ? span.y : 0.000001);
    vec2 across = (cornerUv - uv.xy) / safeSpan;
    vec2 texels = abs(span) * vec2(textureSize(Sampler0, 0));
    vec2 size = texels;
    vec2 at = across * size;

    if (FontPixel.y > 0.0 && texels.y > 0.0) {
        float height = (bottomRight.z / second - topLeft.z / first) / FontPixel.y;
        // Texels are square, which gives the width even of slanted letters
        size = vec2(texels.x * height / texels.y, height);
        at = across * (size + 2.0 * MARGIN) - MARGIN;
    }

    return Glyph(at, size, glyphIndex, column, EffectTime, SHADOW_PASS, vertexColor, uv);
}

void main() {
    Glyph glyph = readGlyph();
    shapeEffects(glyph);
    vec4 color = glyphTexel(glyph, glyph.at) * glyph.tint;
    colorEffects(glyph, color);
    color *= ColorModulator * vertexLight;

    if (color.a < 0.01) discard;

#ifdef PIPELINE
    fragColor = apply_fog(color, sphericalDistance, cylindricalDistance, FogEnvironmentalStart, FogEnvironmentalEnd,
            FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
#else
    float fog = smoothstep(FogStart, max(FogEnd, FogStart + 0.001), cameraDistance) * FogColor.a;
    fragColor = vec4(mix(color.rgb, FogColor.rgb, fog), color.a);
#endif
}
