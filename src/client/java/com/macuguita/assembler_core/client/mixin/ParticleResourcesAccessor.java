package com.macuguita.assembler_core.client.mixin;

//? if >=26.1 {
/*import java.util.Map;

import net.minecraft.client.particle.ParticleResources;
import net.minecraft.client.particle.SpriteSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
//? if >=26.4 {
/^import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.resources.ResourceKey;
^///?} else {
import net.minecraft.resources.ResourceLocation;
//?}

@Mixin(ParticleResources.class)
public interface ParticleResourcesAccessor {
    //? if >=26.4 {
    /^@Accessor("SPRITE_SETS")
    static Map<ResourceKey<ParticleProvider<?>>, SpriteSet> assembler_core$spriteSets() {
        throw new AssertionError("Implemented by a mixin");
    }
    ^///?} else {
    @Accessor("spriteSets")
    Map<ResourceLocation, SpriteSet> assembler_core$spriteSets();
    //?}
}
*///?}
