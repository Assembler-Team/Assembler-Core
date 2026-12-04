package com.macuguita.mod_assembler.client.mixin;

//? if >=26.1 {
/*import java.util.Map;

import net.minecraft.client.particle.ParticleResources;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ParticleResources.class)
public interface ParticleResourcesAccessor {
    @Accessor("spriteSets")
    Map<ResourceLocation, SpriteSet> mod_assembler$spriteSets();
}
*///?}
