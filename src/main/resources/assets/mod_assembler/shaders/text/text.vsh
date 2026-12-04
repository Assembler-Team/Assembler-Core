#version 150

// Draws a glyph on a quad with room around it, so that effects can move it and draw next to it

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV2;

uniform sampler2D Sampler2;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
// The size of a pixel of the font in the units of Position, or zero for text that is not upright
uniform vec2 FontPixel;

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
out float cameraDistance;
flat out float glyphIndex;

void main() {
    // Corners go top left, bottom left, bottom right, top right
    int corner = gl_VertexID % 4;
    vec2 outward = vec2(corner < 2 ? -1.0 : 1.0, corner == 0 || corner == 3 ? -1.0 : 1.0);
    vec3 widened = Position + vec3(outward * MARGIN * FontPixel, 0.0);

    glyphIndex = float(gl_VertexID / 4);
    topLeft = corner == 0 ? vec4(UV0, Position.y, 1.0) : vec4(0.0);
    bottomRight = corner == 2 ? vec4(UV0, Position.y, 1.0) : vec4(0.0);
    column = FontPixel.x > 0.0 ? widened.x / FontPixel.x : glyphIndex * 6.0;
    cornerUv = UV0;
    vertexColor = Color;
    vertexLight = texelFetch(Sampler2, UV2 / 16, 0);
    cameraDistance = length((ModelViewMat * vec4(widened, 1.0)).xyz);
    gl_Position = ProjMat * ModelViewMat * vec4(widened, 1.0);
}
