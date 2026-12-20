package com.macuguita.assembler_core.client.api.render;

import java.util.Objects;

import com.macuguita.assembler_core.client.api.ImGuiHudEvents;
import com.macuguita.assembler_core.client.api.ImGuiScreen;
import com.macuguita.assembler_core.client.impl.ImGuiBackend;
import com.macuguita.assembler_core.client.impl.texture.ImGuiTextureImpl;
import com.macuguita.assembler_core.client.impl.texture.MinecraftTextures;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Contract;

/**
 * Draws Minecraft textures with Dear ImGui. Resource packs apply to them as they do to the game.
 *
 * <p>Usage, inside {@link ImGuiScreen#renderImGui()} or {@link ImGuiHudEvents#RENDER}:
 * <pre>
 * 1. get a texture every frame: ImGuiTextures.of(location of a png, including "textures/" and ".png")
 *        or ImGuiTextures.region(location, u0, v0, u1, v1) for a part of it
 *        or ImGuiTextures.of(sprite) for a sprite you got from one of Minecraft's atlases
 * 2. show it: texture.image(width, height), texture.button(id, width, height) or texture.draw(drawList, ...)
 * </pre>
 *
 * <p>For particles use {@link ImGuiParticles}, and for items {@link ImGuiItems}. All methods must be called on the
 * render thread, inside an ImGui frame.
 */
public final class ImGuiTextures {
    private ImGuiTextures() {}

    /**
     * Gets a whole texture, loading it if Minecraft has not yet. A missing texture shows as Minecraft's missing
     * texture.
     *
     * @param location the location of the texture, such as {@code minecraft:textures/item/diamond.png}
     * @return the texture
     * @throws IllegalStateException if called outside an ImGui frame
     */
    @Contract("_ -> new")
    public static ImGuiTexture of(ResourceLocation location) {
        return region(location, 0.0F, 0.0F, 1.0F, 1.0F);
    }

    /**
     * Gets a part of a texture, loading it if Minecraft has not yet. Coordinates are fractions of the texture's size,
     * so that they stay correct with resource packs of a higher resolution.
     *
     * @param location the location of the texture
     * @param u0 the left edge, from 0 to 1
     * @param v0 the top edge, from 0 to 1
     * @param u1 the right edge, from 0 to 1
     * @param v1 the bottom edge, from 0 to 1
     * @return the part of the texture
     * @throws IllegalStateException if called outside an ImGui frame
     */
    @Contract("_, _, _, _, _ -> new")
    public static ImGuiTexture region(ResourceLocation location, float u0, float v0, float u1, float v1) {
        Objects.requireNonNull(location, "location");
        ImGuiBackend.requireFrame();

        return new ImGuiTextureImpl(MinecraftTextures.id(location), u0, v0, u1, v1);
    }

    /**
     * Gets a sprite of a texture atlas. Animated sprites of an atlas animate here too.
     *
     * @param sprite the sprite
     * @return the sprite's part of its atlas
     * @throws IllegalStateException if called outside an ImGui frame
     */
    @Contract("_ -> new")
    public static ImGuiTexture of(TextureAtlasSprite sprite) {
        Objects.requireNonNull(sprite, "sprite");

        return region(sprite.atlasLocation(), sprite.getU0(), sprite.getV0(), sprite.getU1(), sprite.getV1());
    }
}
