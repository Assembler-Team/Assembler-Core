package com.macuguita.mod_assembler.client.impl.texture;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.ApiStatus;
//? if >=26.1 {
/*import com.mojang.blaze3d.opengl.GlTexture;
import com.mojang.blaze3d.textures.GpuTexture;
*///?}

//? if >=26.1
//import com.macuguita.mod_assembler.client.impl.render.PixelFiltering;

/**
 * Turns Minecraft textures into the OpenGL names that Dear ImGui draws.
 */
@ApiStatus.Internal
public final class MinecraftTextures {
    private MinecraftTextures() {}

    public static int id(ResourceLocation location) {
        AbstractTexture texture = Minecraft.getInstance().getTextureManager().getTexture(location);

        //? if >=26.1 {
        /*return id(texture.getTexture());
        *///?} else {
        return texture.getId();
        //?}
    }

    //? if >=26.1 {
    /*public static int id(GpuTexture texture) {
        int id = ((GlTexture) texture).glId();
        PixelFiltering.add(id);
        return id;
    }
    *///?}
}
