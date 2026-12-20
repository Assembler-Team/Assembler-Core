#version 330
#extension GL_ARB_separate_shader_objects : require

// Draws Dear ImGui since 26.4, where the game may run on Vulkan

layout(std140) uniform ImGuiInfo {
    vec2 Scale;
    vec2 Translation;
};

layout(location = 0) in vec2 Position;
layout(location = 1) in vec2 UV0;
layout(location = 2) in vec4 Color;

layout(location = 0) out vec2 texCoord;
layout(location = 1) out vec4 vertexColor;

void main() {
    gl_Position = vec4(Position * Scale + Translation, 0.0, 1.0);
    texCoord = UV0;
    vertexColor = Color;
}
