package com.macuguita.mod_assembler.client.impl.gpu;

//? if >=26.4 {
/*import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import org.jetbrains.annotations.ApiStatus;
import org.joml.Vector4f;

/^*
 * The Blaze3D kind of {@link StraightAlphaTexture}, filled by {@link BlazeGpuBackend}.
 ^/
@ApiStatus.Internal
final class BlazeStraightAlphaTexture implements StraightAlphaTexture {
    private final int size;
    private final long id;
    private final GpuTexture texture;
    private final GpuTextureView view;

    BlazeStraightAlphaTexture(int size, BlazeTextures textures) {
        this.size = size;
        GpuDevice device = RenderSystem.getDevice();
        texture = device.createTexture("Mod Assembler straight alpha",
                GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_RENDER_ATTACHMENT | GpuTexture.USAGE_COPY_DST,
                GpuFormat.RGBA8_UNORM, size, size, 1, 1);
        view = device.createTextureView(texture);
        device.createCommandEncoder().clearColorTexture(texture, new Vector4f(0.0F));
        id = textures.number(view, BlazeGpuBackend.unsmoothed(), false);
    }

    GpuTextureView view() {
        return view;
    }

    @Override
    public long id() {
        return id;
    }

    @Override
    public int size() {
        return size;
    }

    @Override
    public void close() {
        view.close();
        texture.close();
    }
}
*///?}
