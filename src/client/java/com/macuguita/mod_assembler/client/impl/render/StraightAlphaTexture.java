package com.macuguita.mod_assembler.client.impl.render;

import java.nio.ByteBuffer;

import org.jetbrains.annotations.ApiStatus;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;
import org.lwjgl.opengl.GLCapabilities;

/**
 * A texture holding a copy of a rendered one, with its colors divided by their alpha.
 *
 * <p>Rendering onto a transparent texture leaves translucent pixels with colors already multiplied by their alpha.
 * Dear ImGui multiplies by the alpha again when drawing, which would make them too dark. Render thread only.
 *
 * <p>OpenGL is called directly, as it is the same on every Minecraft version. Every piece of state that is changed is
 * read first and put back, which also keeps what Minecraft remembers about the state true.
 */
@ApiStatus.Internal
final class StraightAlphaTexture {
    // One triangle covering the whole viewport, without any vertex buffer
    private static final String VERTEX_SHADER = """
            #version 150
            void main() {
                vec2 corner = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2);
                gl_Position = vec4(corner * 2.0 - 1.0, 0.0, 1.0);
            }
            """;
    private static final String FRAGMENT_SHADER = """
            #version 150
            uniform sampler2D source;
            out vec4 color;
            void main() {
                vec4 premultiplied = texelFetch(source, ivec2(gl_FragCoord.xy), 0);
                color = premultiplied.a > 0.0
                        ? vec4(min(premultiplied.rgb / premultiplied.a, 1.0), premultiplied.a)
                        : vec4(0.0);
            }
            """;

    private final int size;
    private final int texture;
    private final int framebuffer;
    private final int program;
    private final int vertexArray;
    // Filled by OpenGL on every copy, kept to avoid allocating each frame
    private final int[] previousViewport = new int[4];
    private final int[] previousScissor = new int[4];
    private final ByteBuffer previousColorMask = BufferUtils.createByteBuffer(4);

    StraightAlphaTexture(int size) {
        this.size = size;

        int previousTexture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        int previousFramebuffer = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);

        texture = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, size, size, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE,
                (ByteBuffer) null);

        framebuffer = GL30.glGenFramebuffers();
        GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, framebuffer);
        GL30.glFramebufferTexture2D(GL30.GL_DRAW_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, texture,
                0);

        GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, previousFramebuffer);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, previousTexture);

        program = createProgram();
        vertexArray = GL30.glGenVertexArrays();
    }

    int id() {
        return texture;
    }

    // Minecraft only remembers the bindings made through it, so deleting objects it never saw is safe
    void close() {
        GL11.glDeleteTextures(texture);
        GL30.glDeleteFramebuffers(framebuffer);
        GL30.glDeleteVertexArrays(vertexArray);
        GL20.glDeleteProgram(program);
    }

    /**
     * Copies the rows of a texture of the same size, from the top of the texture down.
     *
     * @param source the texture to copy from
     * @param rows how many rows of pixels to copy
     */
    void copyTopRows(int source, int rows) {
        GLCapabilities capabilities = GL.getCapabilities();
        boolean samplers = capabilities.OpenGL33 || capabilities.GL_ARB_sampler_objects;

        int previousProgram = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        int previousVertexArray = GL11.glGetInteger(GL30.GL_VERTEX_ARRAY_BINDING);
        int previousFramebuffer = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        int previousUnit = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        int previousTexture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        int previousSampler = samplers ? GL11.glGetInteger(GL33.GL_SAMPLER_BINDING) : 0;
        GL11.glGetIntegerv(GL11.GL_VIEWPORT, previousViewport);
        GL11.glGetIntegerv(GL11.GL_SCISSOR_BOX, previousScissor);
        GL11.glGetBooleanv(GL11.GL_COLOR_WRITEMASK, previousColorMask);
        boolean blend = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean depthTest = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        boolean cullFace = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        boolean scissorTest = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);

        GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, framebuffer);
        GL11.glViewport(0, 0, size, size);
        // OpenGL counts rows from the bottom
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(0, size - rows, size, rows);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glColorMask(true, true, true, true);
        GL20.glUseProgram(program);
        GL30.glBindVertexArray(vertexArray);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, source);
        if (samplers) GL33.glBindSampler(0, 0);

        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);

        if (samplers) GL33.glBindSampler(0, previousSampler);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, previousTexture);
        GL13.glActiveTexture(previousUnit);
        GL30.glBindVertexArray(previousVertexArray);
        GL20.glUseProgram(previousProgram);
        GL11.glColorMask(previousColorMask.get(0) != 0, previousColorMask.get(1) != 0, previousColorMask.get(2) != 0,
                previousColorMask.get(3) != 0);
        setEnabled(GL11.GL_CULL_FACE, cullFace);
        setEnabled(GL11.GL_DEPTH_TEST, depthTest);
        setEnabled(GL11.GL_BLEND, blend);
        setEnabled(GL11.GL_SCISSOR_TEST, scissorTest);
        GL11.glScissor(previousScissor[0], previousScissor[1], previousScissor[2], previousScissor[3]);
        GL11.glViewport(previousViewport[0], previousViewport[1], previousViewport[2], previousViewport[3]);
        GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, previousFramebuffer);
    }

    private static void setEnabled(int capability, boolean enabled) {
        if (enabled) {
            GL11.glEnable(capability);
        } else {
            GL11.glDisable(capability);
        }
    }

    private static int createProgram() {
        int vertex = compile(GL20.GL_VERTEX_SHADER, VERTEX_SHADER);
        int fragment = compile(GL20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER);
        int program = GL20.glCreateProgram();
        GL20.glAttachShader(program, vertex);
        GL20.glAttachShader(program, fragment);
        // The sampler uniform keeps its default of texture unit 0
        GL20.glLinkProgram(program);
        GL20.glDeleteShader(vertex);
        GL20.glDeleteShader(fragment);

        if (GL20.glGetProgrami(program, GL20.GL_LINK_STATUS) == GL11.GL_FALSE) {
            throw new IllegalStateException(
                    "Failed to link the straight alpha shader: " + GL20.glGetProgramInfoLog(program));
        }

        return program;
    }

    private static int compile(int type, String source) {
        int shader = GL20.glCreateShader(type);
        GL20.glShaderSource(shader, source);
        GL20.glCompileShader(shader);

        if (GL20.glGetShaderi(shader, GL20.GL_COMPILE_STATUS) == GL11.GL_FALSE) {
            throw new IllegalStateException(
                    "Failed to compile the straight alpha shader: " + GL20.glGetShaderInfoLog(shader));
        }

        return shader;
    }
}
