package com.macuguita.mod_assembler.client.impl.texture;

import java.util.Map;
import java.util.Optional;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.ApiStatus;
//? if >=26.1 {
/*import com.macuguita.mod_assembler.client.mixin.MinecraftAccessor;
import com.macuguita.mod_assembler.client.mixin.ParticleResourcesAccessor;
*///?} else {
import com.macuguita.mod_assembler.client.mixin.ParticleEngineAccessor;
//?}

@ApiStatus.Internal
public final class ParticleSprites {
    private ParticleSprites() {}

    public static Optional<TextureAtlasSprite> get(ResourceLocation particle, int age, int lifetime) {
        SpriteSet sprites = spriteSets().get(particle);

        if (sprites == null) return Optional.empty();

        try {
            return Optional.of(sprites.get(age, lifetime));
        } catch (RuntimeException e) {
            // A particle whose sprite list is empty or was never loaded, which vanilla has no way to ask about
            return Optional.empty();
        }
    }

    private static Map<ResourceLocation, SpriteSet> spriteSets() {
        Minecraft mc = Minecraft.getInstance();

        //? if >=26.1 {
        /*return ((ParticleResourcesAccessor) ((MinecraftAccessor) mc).mod_assembler$particleResources())
                .mod_assembler$spriteSets();
        *///?} else {
        return ((ParticleEngineAccessor) mc.particleEngine).mod_assembler$spriteSets();
        //?}
    }
}
