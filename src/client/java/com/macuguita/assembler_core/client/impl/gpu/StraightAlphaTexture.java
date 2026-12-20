package com.macuguita.assembler_core.client.impl.gpu;

import java.util.List;

import com.mojang.blaze3d.pipeline.RenderTarget;
import org.jetbrains.annotations.ApiStatus;

/**
 * A texture holding copies of rendered ones, with their colors divided by their alpha. Made by a {@link GpuBackend}.
 *
 * <p>Rendering onto a transparent texture leaves translucent pixels with colors already multiplied by their alpha.
 * Dear ImGui multiplies by the alpha again when drawing, which would make them too dark.
 *
 * <p>Areas are given in pixels counted from the bottom left corner, as textures that were rendered into are laid out.
 * Render thread only.
 */
@ApiStatus.Internal
public interface StraightAlphaTexture extends AutoCloseable {
    // The identifier to give to Dear ImGui
    long id();

    int size();

    @Override
    void close();

    // Copies the rows of a rendered texture of the same size, from the top of the texture down
    default void copyTopRows(RenderTarget source, int rows) {
        GpuBackend.get().copyStraightAlpha(source,
                List.of(new Copy(this, 0, size() - rows, 0, size() - rows, size(), rows)));
    }

    // An area to copy, and where to
    record Copy(StraightAlphaTexture target, int sourceX, int sourceY, int x, int y, int width, int height) {}
}
