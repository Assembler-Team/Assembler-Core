package com.macuguita.assembler_core.client.impl.texture;

import com.macuguita.assembler_core.client.impl.gpu.GpuBackend;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.ApiStatus;

/**
 * Turns Minecraft textures into the identifiers that Dear ImGui draws.
 */
@ApiStatus.Internal
public final class MinecraftTextures {
    private MinecraftTextures() {}

    public static long id(ResourceLocation location) {
        return GpuBackend.get().textureId(location);
    }
}
