package com.macuguita.assembler_core.client.impl.gpu;

//? if <26.4 {
import java.nio.ByteBuffer;
import java.util.List;

import com.macuguita.imgui.ImDrawData;
import com.macuguita.imgui.ImFontAtlas;
import com.macuguita.imgui.gl3.ImGuiImplGl3;
import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.ApiStatus;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL21;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;
import org.lwjgl.opengl.GLCapabilities;
//? if >=26.1 {
/*import java.util.Objects;

import com.mojang.blaze3d.opengl.GlTexture;
*///?}

/**
 * Draws Dear ImGui with the OpenGL backend of imgui-java, on Minecraft's OpenGL context. Texture identifiers are the
 * names OpenGL knows the textures by.
 */
@ApiStatus.Internal
final class GlGpuBackend implements GpuBackend {
    // macOS needs this for Minecraft's OpenGL 3.2 core context
    private static final String GLSL_VERSION = "#version 150";
    // Shows a texture with a single channel as white of that opacity
    private static final int[] ALPHA_AS_WHITE = {GL11.GL_ONE, GL11.GL_ONE, GL11.GL_ONE, GL11.GL_RED};
    private static final ByteBuffer PREVIOUS_COLOR_MASK = BufferUtils.createByteBuffer(4);

    private final ImGuiImplGl3 glBackend = new ImGuiImplGl3();
    // The font texture uploaded here, or 0 while the backend's own is in use
    private int fonts;

    GlGpuBackend() {
        if (!glBackend.init(GLSL_VERSION)) {
            throw new IllegalStateException("Failed to initialize the ImGui OpenGL backend");
        }
    }

    @Override
    public void newFrame() {
        glBackend.newFrame();
        //? if >=26.1
        //PixelFiltering.clear();
    }

    @Override
    public void render(ImDrawData drawData) {
        // The GL backend restores most of its own state, but not the framebuffer, color mask or logic op
        int previousFramebuffer = GL30.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        GL11.glGetBooleanv(GL11.GL_COLOR_WRITEMASK, PREVIOUS_COLOR_MASK);
        boolean logicOp = GL11.glIsEnabled(GL11.GL_COLOR_LOGIC_OP);

        GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, 0);
        GL11.glColorMask(true, true, true, true);
        if (logicOp) GL11.glDisable(GL11.GL_COLOR_LOGIC_OP);
        //? if >=26.1
        //PixelFiltering.apply();

        try {
            glBackend.renderDrawData(drawData);
        } finally {
            //? if >=26.1
            //PixelFiltering.restore();
            if (logicOp) GL11.glEnable(GL11.GL_COLOR_LOGIC_OP);
            GL11.glColorMask(PREVIOUS_COLOR_MASK.get(0) != 0, PREVIOUS_COLOR_MASK.get(1) != 0,
                    PREVIOUS_COLOR_MASK.get(2) != 0, PREVIOUS_COLOR_MASK.get(3) != 0);
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, previousFramebuffer);
        }
    }

    @Override
    public long textureId(ResourceLocation location) {
        AbstractTexture texture = Minecraft.getInstance().getTextureManager().getTexture(location);

        //? if >=26.1 {
        /*int id = ((GlTexture) texture.getTexture()).glId();
        PixelFiltering.add(id);

        return id;
        *///?} else {
        return texture.getId();
        //?}
    }

    @Override
    public StraightAlphaTexture createStraightAlphaTexture(int size) {
        return new GlStraightAlphaTexture(size);
    }

    @Override
    public void copyStraightAlpha(RenderTarget source, List<StraightAlphaTexture.Copy> copies) {
        //? if >=26.1 {
        /*GlStraightAlphaTexture.copy(
                ((GlTexture) Objects.requireNonNull(source.getColorTexture(), "source color texture")).glId(), copies);
        *///?} else {
        GlStraightAlphaTexture.copy(source.getColorTextureId(), copies);
        //?}
    }

    @Override
    public boolean supportsOpacityFonts() {
        GLCapabilities capabilities = GL.getCapabilities();

        return capabilities.OpenGL33 || capabilities.GL_ARB_texture_swizzle;
    }

    @Override
    public boolean uploadOpacityFonts(ImFontAtlas atlas, ByteBuffer pixels, int width, int height) {
        deleteFonts();

        int previousTexture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        int previousUnpackBuffer = GL11.glGetInteger(GL21.GL_PIXEL_UNPACK_BUFFER_BINDING);
        int previousAlignment = GL11.glGetInteger(GL11.GL_UNPACK_ALIGNMENT);
        int previousRowLength = GL11.glGetInteger(GL11.GL_UNPACK_ROW_LENGTH);
        int previousSkippedPixels = GL11.glGetInteger(GL11.GL_UNPACK_SKIP_PIXELS);
        int previousSkippedRows = GL11.glGetInteger(GL11.GL_UNPACK_SKIP_ROWS);

        try {
            GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, 0);
            setUnpacking(1, 0, 0, 0);

            fonts = GL11.glGenTextures();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, fonts);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_MAX_LEVEL, 0);
            GL11.glTexParameteriv(GL11.GL_TEXTURE_2D, GL33.GL_TEXTURE_SWIZZLE_RGBA, ALPHA_AS_WHITE);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_R8, width, height, 0, GL11.GL_RED,
                    GL11.GL_UNSIGNED_BYTE, pixels);
        } finally {
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, previousTexture);
            setUnpacking(previousAlignment, previousRowLength, previousSkippedPixels, previousSkippedRows);
            GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, previousUnpackBuffer);
        }

        atlas.setTexID(fonts);
        // The pixels are on the graphics card now
        atlas.clearTexData();

        return drainErrors();
    }

    @Override
    public boolean uploadColorFonts(ImFontAtlas atlas) {
        deleteFonts();
        int previousUnpackBuffer = GL11.glGetInteger(GL21.GL_PIXEL_UNPACK_BUFFER_BINDING);
        int previousAlignment = GL11.glGetInteger(GL11.GL_UNPACK_ALIGNMENT);
        int previousRowLength = GL11.glGetInteger(GL11.GL_UNPACK_ROW_LENGTH);
        int previousSkippedPixels = GL11.glGetInteger(GL11.GL_UNPACK_SKIP_PIXELS);
        int previousSkippedRows = GL11.glGetInteger(GL11.GL_UNPACK_SKIP_ROWS);

        try {
            GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, 0);
            setUnpacking(4, 0, 0, 0);
            glBackend.destroyFontsTexture();
            glBackend.createFontsTexture();
        } finally {
            setUnpacking(previousAlignment, previousRowLength, previousSkippedPixels, previousSkippedRows);
            GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, previousUnpackBuffer);
        }

        return drainErrors();
    }

    @Override
    public void close() {
        deleteFonts();
        glBackend.shutdown();
        GlStraightAlphaTexture.closeShared();
    }

    // The backend keeps the texture it made at the start, unused: without one, it would build its own again on the next
    // frame, replacing the one uploaded here
    private void deleteFonts() {
        if (fonts != 0) {
            GL11.glDeleteTextures(fonts);
            fonts = 0;
        }

        // Only errors of the upload that follows are of interest
        drainErrors();
    }

    private static boolean drainErrors() {
        boolean clean = true;

        while (GL11.glGetError() != GL11.GL_NO_ERROR) {
            clean = false;
        }

        return clean;
    }

    private static void setUnpacking(int alignment, int rowLength, int skippedPixels, int skippedRows) {
        GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, alignment);
        GL11.glPixelStorei(GL11.GL_UNPACK_ROW_LENGTH, rowLength);
        GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_PIXELS, skippedPixels);
        GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_ROWS, skippedRows);
    }
}
//?}
