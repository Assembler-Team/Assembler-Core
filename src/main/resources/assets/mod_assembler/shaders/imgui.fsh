#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D Sampler0;

layout(location = 0) in vec2 texCoord;
layout(location = 1) in vec4 vertexColor;

layout(location = 0) out vec4 fragColor;

void main() {
#ifdef STRAIGHT_ALPHA
    // Copies pixels, dividing their colors by their alpha. The texture coordinates are in pixels
    vec4 source = texelFetch(Sampler0, ivec2(texCoord), 0);
    fragColor = source.a > 0.0 ? vec4(min(source.rgb / source.a, 1.0), source.a) : vec4(0.0);
#elif defined(OPACITY_TEXTURE)
    fragColor = vertexColor * vec4(1.0, 1.0, 1.0, texture(Sampler0, texCoord).r);
#else
    fragColor = vertexColor * texture(Sampler0, texCoord);
#endif
}
