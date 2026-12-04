package com.macuguita.mod_assembler.client.impl.texture;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.ApiStatus;
//? if >=1.21 {
import net.minecraft.client.resources.metadata.gui.GuiSpriteScaling;
//?} else {
/*import com.macuguita.mod_assembler.client.impl.backport.GuiSpriteScaling;
*///?}
//? if >=26.1 {
/*import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.metadata.gui.GuiMetadataSection;
import net.minecraft.data.AtlasIds;
*///?} elif >=1.21 {
import net.minecraft.client.gui.GuiSpriteManager;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
//?} else {
/*import com.macuguita.mod_assembler.client.impl.backport.GuiSpriteTextures;
*///?}

/**
 * Looks up GUI sprites: where their pixels are, and how they scale. Looked up anew for every draw, as resource reloads
 * move and change them.
 */
@ApiStatus.Internal
final class GuiSprites {
    private GuiSprites() {}

    record Sprite(long textureId, float u0, float v0, float u1, float v1, GuiSpriteScaling scaling) {}

    static Sprite get(ResourceLocation id) {
        Minecraft mc = Minecraft.getInstance();

        //? if >=26.1 {
        /*TextureAtlasSprite sprite = mc.getAtlasManager().getAtlasOrThrow(AtlasIds.GUI).getSprite(id);
        GuiSpriteScaling scaling = sprite.contents().getAdditionalMetadata(GuiMetadataSection.TYPE)
                .orElse(GuiMetadataSection.DEFAULT).scaling();

        return of(sprite, scaling);
        *///?} elif >=1.21 {
        GuiSpriteManager sprites = mc.getGuiSprites();
        TextureAtlasSprite sprite = sprites.getSprite(id);

        return of(sprite, sprites.getSpriteScaling(sprite));
        //?} else {
        /*// Without a GUI atlas, every sprite is a texture of its own
        GuiSpriteTextures.Loaded loaded = GuiSpriteTextures.get(mc.getTextureManager(), id);

        return new Sprite(MinecraftTextures.id(loaded.texture()), 0.0F, 0.0F, 1.0F, 1.0F, loaded.scaling());
        *///?}
    }

    //? if >=1.21 {
    private static Sprite of(TextureAtlasSprite sprite, GuiSpriteScaling scaling) {
        return new Sprite(MinecraftTextures.id(sprite.atlasLocation()), sprite.getU0(), sprite.getV0(), sprite.getU1(),
                sprite.getV1(), scaling);
    }
    //?}
}
