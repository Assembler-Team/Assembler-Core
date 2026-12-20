package com.macuguita.assembler_core.client.impl.gpu;

//? if <26.4 {
import java.nio.ByteBuffer;
import java.util.List;

import org.jetbrains.annotations.ApiStatus;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL21;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;
import org.lwjgl.opengl.GLCapabilities;

/**
 * The OpenGL kind of {@link StraightAlphaTexture}.
 *
 * <p>OpenGL is called directly, as it is the same on every version of Minecraft that uses it. Every piece of state that
 * is changed is read first and put back, which also keeps what Minecraft remembers about the state true.
 */
@ApiStatus.Internal
final class GlStraightAlphaTexture implements StraightAlphaTexture {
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
            uniform ivec2 offset;
            out vec4 color;
            void main() {
                vec4 premultiplied = texelFetch(source, ivec2(gl_FragCoord.xy) + offset, 0);
                color = premultiplied.a > 0.0
                        ? vec4(min(premultiplied.rgb / premultiplied.a, 1.0), premultiplied.a)
                        : vec4(0.0);
            }
            """;
    // Filled by OpenGL on every copy, kept to avoid allocating each frame
    private static final int[] PREVIOUS_VIEWPORT = new int[4];
    private static final int[] PREVIOUS_SCISSOR = new int[4];
    private static final int[] PREVIOUS_POLYGON_MODE = new int[2];
    private static final float[] PREVIOUS_CLEAR_COLOR = new float[4];
    private static final ByteBuffer PREVIOUS_COLOR_MASK = BufferUtils.createByteBuffer(4);

    // Shared by all instances, created with the first one
    private static int program;
    private static int offsetUniform;
    private static int vertexArray;

    private final int size;
    private final int texture;
    private final int framebuffer;

    GlStraightAlphaTexture(int size) {
        this.size = size;

        if (program == 0) {
            program = createProgram();
            offsetUniform = GL20.glGetUniformLocation(program, "offset");
            vertexArray = GL30.glGenVertexArrays();
        }

        int previousTexture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        int previousUnpackBuffer = GL11.glGetInteger(GL21.GL_PIXEL_UNPACK_BUFFER_BINDING);
        int previousFramebuffer = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        boolean scissorTest = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
        GL11.glGetFloatv(GL11.GL_COLOR_CLEAR_VALUE, PREVIOUS_CLEAR_COLOR);
        GL11.glGetBooleanv(GL11.GL_COLOR_WRITEMASK, PREVIOUS_COLOR_MASK);

        try {
            GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, 0);
            texture = GL11.glGenTextures();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, size, size, 0, GL11.GL_RGBA,
                    GL11.GL_UNSIGNED_BYTE, (ByteBuffer) null);

            framebuffer = GL30.glGenFramebuffers();
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, framebuffer);
            GL30.glFramebufferTexture2D(GL30.GL_DRAW_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D,
                    texture, 0);

            if (scissorTest) GL11.glDisable(GL11.GL_SCISSOR_TEST);
            GL11.glColorMask(true, true, true, true);
            GL11.glClearColor(0.0F, 0.0F, 0.0F, 0.0F);
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
        } finally {
            GL11.glClearColor(PREVIOUS_CLEAR_COLOR[0], PREVIOUS_CLEAR_COLOR[1], PREVIOUS_CLEAR_COLOR[2],
                    PREVIOUS_CLEAR_COLOR[3]);
            GL11.glColorMask(PREVIOUS_COLOR_MASK.get(0) != 0, PREVIOUS_COLOR_MASK.get(1) != 0,
                    PREVIOUS_COLOR_MASK.get(2) != 0, PREVIOUS_COLOR_MASK.get(3) != 0);
            if (scissorTest) GL11.glEnable(GL11.GL_SCISSOR_TEST);
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, previousFramebuffer);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, previousTexture);
            GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, previousUnpackBuffer);
        }
    }

    @Override
    public long id() {
        return texture;
    }

    @Override
    public int size() {
        return size;
    }

    // Minecraft only remembers the bindings made through it, so deleting objects it never saw is safe
    @Override
    public void close() {
        GL11.glDeleteTextures(texture);
        GL30.glDeleteFramebuffers(framebuffer);
    }

    static void closeShared() {
        if (program != 0) {
            GL20.glDeleteProgram(program);
            program = 0;
            offsetUniform = 0;
        }

        if (vertexArray != 0) {
            GL30.glDeleteVertexArrays(vertexArray);
            vertexArray = 0;
        }
    }

    // Copies areas of the texture with the given name into textures of this kind
    static void copy(int source, List<Copy> copies) {
        if (copies.isEmpty()) return;

        GLCapabilities capabilities = GL.getCapabilities();
        boolean samplers = capabilities.OpenGL33 || capabilities.GL_ARB_sampler_objects;

        int previousProgram = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        int previousVertexArray = GL11.glGetInteger(GL30.GL_VERTEX_ARRAY_BINDING);
        int previousFramebuffer = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        int previousUnit = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        int previousTexture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        int previousSampler = samplers ? GL11.glGetInteger(GL33.GL_SAMPLER_BINDING) : 0;
        GL11.glGetIntegerv(GL11.GL_VIEWPORT, PREVIOUS_VIEWPORT);
        GL11.glGetIntegerv(GL11.GL_SCISSOR_BOX, PREVIOUS_SCISSOR);
        GL11.glGetIntegerv(GL11.GL_POLYGON_MODE, PREVIOUS_POLYGON_MODE);
        GL11.glGetBooleanv(GL11.GL_COLOR_WRITEMASK, PREVIOUS_COLOR_MASK);
        boolean blend = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean depthTest = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        boolean cullFace = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        boolean scissorTest = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
        boolean logicOp = GL11.glIsEnabled(GL11.GL_COLOR_LOGIC_OP);

        try {
            GL11.glEnable(GL11.GL_SCISSOR_TEST);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDisable(GL11.GL_CULL_FACE);
            if (logicOp) GL11.glDisable(GL11.GL_COLOR_LOGIC_OP);
            GL11.glPolygonMode(GL11.GL_FRONT_AND_BACK, GL11.GL_FILL);
            GL11.glColorMask(true, true, true, true);
            GL20.glUseProgram(program);
            GL30.glBindVertexArray(vertexArray);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, source);
            if (samplers) GL33.glBindSampler(0, 0);

            for (Copy copy : copies) {
                GlStraightAlphaTexture target = (GlStraightAlphaTexture) copy.target();
                GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, target.framebuffer);
                GL11.glViewport(0, 0, target.size, target.size);
                GL11.glScissor(copy.x(), copy.y(), copy.width(), copy.height());
                GL20.glUniform2i(offsetUniform, copy.sourceX() - copy.x(), copy.sourceY() - copy.y());
                GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
            }
        } finally {
            if (samplers) GL33.glBindSampler(0, previousSampler);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, previousTexture);
            GL13.glActiveTexture(previousUnit);
            GL30.glBindVertexArray(previousVertexArray);
            GL20.glUseProgram(previousProgram);
            GL11.glColorMask(PREVIOUS_COLOR_MASK.get(0) != 0, PREVIOUS_COLOR_MASK.get(1) != 0,
                    PREVIOUS_COLOR_MASK.get(2) != 0, PREVIOUS_COLOR_MASK.get(3) != 0);
            GL11.glPolygonMode(GL11.GL_FRONT_AND_BACK, PREVIOUS_POLYGON_MODE[0]);
            if (logicOp) GL11.glEnable(GL11.GL_COLOR_LOGIC_OP);
            restoreCapability(GL11.GL_CULL_FACE, cullFace);
            restoreCapability(GL11.GL_DEPTH_TEST, depthTest);
            restoreCapability(GL11.GL_BLEND, blend);
            restoreCapability(GL11.GL_SCISSOR_TEST, scissorTest);
            GL11.glScissor(PREVIOUS_SCISSOR[0], PREVIOUS_SCISSOR[1], PREVIOUS_SCISSOR[2], PREVIOUS_SCISSOR[3]);
            GL11.glViewport(PREVIOUS_VIEWPORT[0], PREVIOUS_VIEWPORT[1], PREVIOUS_VIEWPORT[2], PREVIOUS_VIEWPORT[3]);
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, previousFramebuffer);
        }
    }

    private static void restoreCapability(int capability, boolean enabled) {
        if (enabled) {
            GL11.glEnable(capability);
        } else {
            GL11.glDisable(capability);
        }
    }

    private static int createProgram() {
        int vertex = compile(GL20.GL_VERTEX_SHADER, VERTEX_SHADER);
        int fragment;

        try {
            fragment = compile(GL20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER);
        } catch (RuntimeException e) {
            GL20.glDeleteShader(vertex);
            throw e;
        }

        int program = GL20.glCreateProgram();
        GL20.glAttachShader(program, vertex);
        GL20.glAttachShader(program, fragment);
        // The sampler uniform keeps its default of texture unit 0
        GL20.glLinkProgram(program);
        GL20.glDeleteShader(vertex);
        GL20.glDeleteShader(fragment);

        if (GL20.glGetProgrami(program, GL20.GL_LINK_STATUS) == GL11.GL_FALSE) {
            String log = GL20.glGetProgramInfoLog(program);
            GL20.glDeleteProgram(program);
            throw new IllegalStateException("Failed to link the straight alpha shader: " + log);
        }

        return program;
    }

    private static int compile(int type, String source) {
        int shader = GL20.glCreateShader(type);
        GL20.glShaderSource(shader, source);
        GL20.glCompileShader(shader);

        if (GL20.glGetShaderi(shader, GL20.GL_COMPILE_STATUS) == GL11.GL_FALSE) {
            String log = GL20.glGetShaderInfoLog(shader);
            GL20.glDeleteShader(shader);
            throw new IllegalStateException("Failed to compile the straight alpha shader: " + log);
        }

        return shader;
    }
}
//?}
