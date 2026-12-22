package com.macuguita.assembler_core.client.impl.gpu;

import java.nio.ByteBuffer;
import java.util.List;

import com.macuguita.imgui.ImDrawData;
import com.macuguita.imgui.ImFontAtlas;
import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.Nullable;

/**
 * Everything Assembler Core asks of the graphics card on behalf of Dear ImGui. How Minecraft talks to it differs between
 * versions, so each way has its own implementation, and nothing outside this package depends on one. The texture
 * identifiers it hands out only mean something to it. Render thread only.
 */
@ApiStatus.Internal
public interface GpuBackend {
    // The one for the version of Minecraft this was built for, made when first asked for. The ImGui context has to exist
    static GpuBackend get() {
        GpuBackend backend = Holder.backend;

        if (backend == null) {
            //? if >=26.4 {
            /*backend = new BlazeGpuBackend();
            *///?} else {
            backend = new GlGpuBackend();
            //?}
            Holder.backend = backend;
        }

        return backend;
    }

    // Before ImGui.newFrame
    void newFrame();

    // Draws the frame over everything Minecraft rendered
    void render(ImDrawData drawData);

    // The identifier to give to Dear ImGui for a texture of Minecraft's, which is loaded if it was not yet. It is shown
    // without smoothing
    long textureId(ResourceLocation location);

    StraightAlphaTexture createStraightAlphaTexture(int size);

    // Copies areas of a rendered texture into textures made here
    void copyStraightAlpha(RenderTarget source, List<StraightAlphaTexture.Copy> copies);

    // Whether a font texture with only the opacity of each pixel can be shown as white of that opacity
    boolean supportsOpacityFonts();

    // Replaces the font texture of Dear ImGui with one byte per pixel. False if the graphics card refused it
    boolean uploadOpacityFonts(ImFontAtlas atlas, ByteBuffer pixels, int width, int height);

    // Replaces the font texture of Dear ImGui with one in full color. False if the graphics card refused it
    boolean uploadColorFonts(ImFontAtlas atlas);

    default void close() {}

    static void reset() {
        Holder.backend = null;
    }

    final class Holder {
        @Nullable
        private static GpuBackend backend;

        private Holder() {}
    }
}
