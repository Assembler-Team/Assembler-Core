#version 150

// Draws a glyph on a quad with room around it, so that effects can move it and draw next to it

#ifdef PIPELINE
//!includes
#endif

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV2;

uniform sampler2D Sampler2;
#ifndef PIPELINE
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
// The size of a pixel of the font in the units of Position, or zero for text that is not upright
uniform vec2 FontPixel;
#endif

// In pixels of the font, on every side
const float MARGIN = 2.0;

out vec4 vertexColor;
out vec4 vertexLight;
out vec2 cornerUv;
// Texture coordinates and height of the top left and bottom right corners, weighted by w. Both triangles of a quad hold
// both corners, so every pixel can work them out
out vec4 topLeft;
out vec4 bottomRight;
out float column;
flat out float glyphIndex;
#ifdef PIPELINE
out float sphericalDistance;
out float cylindricalDistance;
flat out float shadowFlag;
flat out vec2 fontPixel;
#else
out float cameraDistance;
#endif

void main() {
#ifdef PIPELINE
    // Pipelines share their uniforms between draws, so what differs between glyphs travels in the unused bits of UV2
    vec2 FontPixel = vec2(float((UV2.y >> 8) & 255) / 8.0);
    float index = float((UV2.x >> 8) & 255) * 0.5;
    ivec2 light = UV2 & 240;
    shadowFlag = float(UV2.x & 1);
    fontPixel = FontPixel;
#else
    float index = float(gl_VertexID / 4);
    ivec2 light = UV2;
#endif
    // Corners go top left, bottom left, bottom right, top right
    int corner = gl_VertexID % 4;
    vec2 outward = vec2(corner < 2 ? -1.0 : 1.0, corner == 0 || corner == 3 ? -1.0 : 1.0);
    vec3 widened = Position + vec3(outward * MARGIN * FontPixel, 0.0);

    glyphIndex = index;
    topLeft = corner == 0 ? vec4(UV0, Position.y, 1.0) : vec4(0.0);
    bottomRight = corner == 2 ? vec4(UV0, Position.y, 1.0) : vec4(0.0);
    column = FontPixel.x > 0.0 ? widened.x / FontPixel.x : glyphIndex * 6.0;
    cornerUv = UV0;
    vertexColor = Color;
    vertexLight = texelFetch(Sampler2, light / 16, 0);
#ifdef PIPELINE
    sphericalDistance = fog_spherical_distance(widened);
    cylindricalDistance = fog_cylindrical_distance(widened);
#else
    cameraDistance = length((ModelViewMat * vec4(widened, 1.0)).xyz);
#endif
    gl_Position = ProjMat * ModelViewMat * vec4(widened, 1.0);
}
