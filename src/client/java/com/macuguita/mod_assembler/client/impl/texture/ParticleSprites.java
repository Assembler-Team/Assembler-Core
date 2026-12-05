package com.macuguita.mod_assembler.client.impl.texture;

import java.util.Optional;

import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.Nullable;
//? if >=26.4 {
/*import com.macuguita.mod_assembler.client.mixin.ParticleResourcesAccessor;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.resources.ResourceKey;
*///?} elif >=26.1 {
/*import com.macuguita.mod_assembler.client.mixin.MinecraftAccessor;
import com.macuguita.mod_assembler.client.mixin.ParticleResourcesAccessor;
import net.minecraft.client.Minecraft;
*///?} else {
import com.macuguita.mod_assembler.client.mixin.ParticleEngineAccessor;
import net.minecraft.client.Minecraft;
//?}

@ApiStatus.Internal
public final class ParticleSprites {
    private ParticleSprites() {}

    public static Optional<TextureAtlasSprite> get(ResourceLocation particle, int age, int lifetime) {
        SpriteSet sprites = spriteSet(particle);

        if (sprites == null) return Optional.empty();

        try {
            return Optional.of(sprites.get(age, lifetime));
        } catch (RuntimeException e) {
            // A particle whose sprite list is empty or was never loaded, which vanilla has no way to ask about
            return Optional.empty();
        }
    }

    @Nullable
    private static SpriteSet spriteSet(ResourceLocation particle) {
        //? if >=26.4 {
        /*return ParticleResourcesAccessor.mod_assembler$spriteSets()
                .get(ResourceKey.create(ClientRegistries.PARTICLE_PROVIDER, particle));
        *///?} elif >=26.1 {
        /*return ((ParticleResourcesAccessor) ((MinecraftAccessor) Minecraft.getInstance()).mod_assembler$particleResources())
                .mod_assembler$spriteSets()
                .get(particle);
        *///?} else {
        return ((ParticleEngineAccessor) Minecraft.getInstance().particleEngine).mod_assembler$spriteSets().get(particle);
        //?}
    }
}
