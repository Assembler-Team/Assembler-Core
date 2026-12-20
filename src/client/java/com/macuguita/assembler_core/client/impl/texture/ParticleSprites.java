package com.macuguita.assembler_core.client.impl.texture;

import java.util.Optional;

import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.ApiStatus;
//? if >=26.4 {
/*import com.macuguita.assembler_core.client.mixin.ParticleResourcesAccessor;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.resources.ResourceKey;
*///?} elif >=26.1 {
/*import com.macuguita.assembler_core.client.mixin.MinecraftAccessor;
import com.macuguita.assembler_core.client.mixin.ParticleResourcesAccessor;
import net.minecraft.client.Minecraft;
*///?} else {
import com.macuguita.assembler_core.client.mixin.ParticleEngineAccessor;
import net.minecraft.client.Minecraft;
//?}

@ApiStatus.Internal
public final class ParticleSprites {
    private ParticleSprites() {}

    public static Optional<TextureAtlasSprite> get(ResourceLocation particle, int age, int lifetime) {
        Optional<SpriteSet> sprites = spriteSet(particle);

        if (sprites.isEmpty()) return Optional.empty();

        try {
            return Optional.of(sprites.get().get(age, lifetime));
        } catch (RuntimeException e) {
            // A particle whose sprite list is empty or was never loaded, which vanilla has no way to ask about
            return Optional.empty();
        }
    }

    private static Optional<SpriteSet> spriteSet(ResourceLocation particle) {
        //? if >=26.4 {
        /*return Optional.ofNullable(ParticleResourcesAccessor.assembler_core$spriteSets()
                .get(ResourceKey.create(ClientRegistries.PARTICLE_PROVIDER, particle)));
        *///?} elif >=26.1 {
        /*return Optional.ofNullable(((ParticleResourcesAccessor) ((MinecraftAccessor) Minecraft.getInstance())
                .assembler_core$particleResources())
                .assembler_core$spriteSets()
                .get(particle));
        *///?} else {
        return Optional.ofNullable(((ParticleEngineAccessor) Minecraft.getInstance().particleEngine)
                .assembler_core$spriteSets()
                .get(particle));
        //?}
    }
}
