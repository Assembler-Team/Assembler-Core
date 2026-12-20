package com.macuguita.assembler_core.client.impl.texture;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.metadata.gui.GuiSpriteScaling;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.ApiStatus;
//? if >=1.20.2 {
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
//?} else {
/*import com.macuguita.assembler_core.client.impl.backport.GuiSpriteTextures;
*///?}
//? if >=26.1 {
/*import net.minecraft.client.resources.metadata.gui.GuiMetadataSection;
import net.minecraft.data.AtlasIds;
*///?} elif >=1.20.2 {
import net.minecraft.client.gui.GuiSpriteManager;
//?}

/**
 * Looks up GUI sprites: where their pixels are, and how they scale. Looked up anew for every draw, as resource reloads
 * move and change them.
 */
@ApiStatus.Internal
final class GuiSprites {
    private GuiSprites() {}

    record Sprite(long textureId, float u0, float v0, float u1, float v1, GuiSpriteScaling scaling,
            SpriteMetadata.Extras extras, int width, int height) {}

    static Sprite get(ResourceLocation id) {
        Minecraft mc = Minecraft.getInstance();
        SpriteMetadata.Extras extras = SpriteMetadata.extrasForSprite(id);

        //? if >=26.1 {
        /*TextureAtlasSprite sprite = mc.getAtlasManager().getAtlasOrThrow(AtlasIds.GUI).getSprite(id);
        GuiSpriteScaling scaling = sprite.contents().getAdditionalMetadata(GuiMetadataSection.TYPE)
                .orElse(GuiMetadataSection.DEFAULT).scaling();

        return of(sprite, scaling, extras);
        *///?} elif >=1.20.2 {
        GuiSpriteManager sprites = mc.getGuiSprites();
        TextureAtlasSprite sprite = sprites.getSprite(id);

        return of(sprite, sprites.getSpriteScaling(sprite), extras);
        //?} else {
        /*// Without a GUI atlas, every sprite is a texture of its own
        GuiSpriteTextures.Loaded loaded = GuiSpriteTextures.get(mc.getTextureManager(), id);
        GuiSpriteScaling scaling = loaded.scaling();
        int width;
        int height;

        if (scaling instanceof GuiSpriteScaling.NineSlice nineSlice) {
            width = nineSlice.width();
            height = nineSlice.height();
        } else if (scaling instanceof GuiSpriteScaling.Tile tile) {
            width = tile.width();
            height = tile.height();
        } else {
            SpriteMetadata.Size size = SpriteMetadata.sizeForSpriteFile(id);
            width = size.width();
            height = size.height();
        }

        return new Sprite(MinecraftTextures.id(loaded.texture()), 0.0F, 0.0F, 1.0F, 1.0F, scaling, extras, width,
                height);
        *///?}
    }

    static Sprite getTexture(ResourceLocation texture) {
        SpriteMetadata.TextureInfo info = SpriteMetadata.forTexture(texture);

        return new Sprite(MinecraftTextures.id(texture), 0.0F, 0.0F, 1.0F, 1.0F, info.scaling(), info.extras(),
                info.width(), info.height());
    }

    //? if >=1.20.2 {
    private static Sprite of(TextureAtlasSprite sprite, GuiSpriteScaling scaling, SpriteMetadata.Extras extras) {
        int width = SpriteMetadata.scalingWidth(scaling, sprite.contents().width());
        int height = SpriteMetadata.scalingHeight(scaling, sprite.contents().height());

        return new Sprite(MinecraftTextures.id(sprite.atlasLocation()), sprite.getU0(), sprite.getV0(), sprite.getU1(),
                sprite.getV1(), scaling, extras, width, height);
    }
    //?}
}
