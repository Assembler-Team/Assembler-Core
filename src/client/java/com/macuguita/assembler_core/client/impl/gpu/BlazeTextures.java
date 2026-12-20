package com.macuguita.assembler_core.client.impl.gpu;

//? if >=26.4 {
/*import java.util.Optional;

import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTextureView;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.Reference2LongMap;
import it.unimi.dsi.fastutil.objects.Reference2LongOpenHashMap;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.Nullable;

/^*
 * Numbers textures for Dear ImGui, which refers to them by a number. Blaze3D's textures have none of their own, as what
 * lies behind them depends on whether the game runs on Vulkan or OpenGL. A view keeps its number for as long as it is
 * open, and a number is never used twice.
 ^/
@ApiStatus.Internal
final class BlazeTextures {
    private final Long2ObjectMap<@Nullable Texture> textures = new Long2ObjectOpenHashMap<>();
    private final Reference2LongMap<GpuTextureView> numbers = new Reference2LongOpenHashMap<>();
    // Zero is what Dear ImGui takes for no texture
    private long next = 1L;

    long number(GpuTextureView view, GpuSampler sampler, boolean opacity) {
        long number = numbers.getLong(view);

        if (number == 0L) {
            number = next++;
            numbers.put(view, number);
            textures.put(number, new Texture(view, sampler, opacity));
            return number;
        }

        Texture existing = textures.get(number);

        if (existing == null || existing.sampler() != sampler || existing.opacity() != opacity) {
            textures.put(number, new Texture(view, sampler, opacity));
        }

        return number;
    }

    Optional<Texture> get(long number) {
        Texture texture = textures.get(number);

        return texture == null || texture.view().isClosed() ? Optional.empty() : Optional.of(texture);
    }

    // Resource reloads close textures without telling
    void forgetClosed() {
        textures.values().removeIf(texture -> texture == null || texture.view().isClosed());
        numbers.keySet().removeIf(GpuTextureView::isClosed);
    }

    // Whether the view holds nothing but opacity, to be shown as white of that opacity
    record Texture(GpuTextureView view, GpuSampler sampler, boolean opacity) {}
}
*///?}
