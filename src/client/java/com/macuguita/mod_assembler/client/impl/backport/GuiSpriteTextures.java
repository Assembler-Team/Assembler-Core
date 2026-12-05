package com.macuguita.mod_assembler.client.impl.backport;

//? if <1.21 {
/*import java.io.IOException;

import com.macuguita.mod_assembler.client.impl.ModAssemblerConstants;
import com.mojang.logging.LogUtils;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jetbrains.annotations.ApiStatus;
import org.slf4j.Logger;

// Stands in for vanilla's GuiSpriteManager. Each sprite is registered as a texture of its own, which the texture
// manager reloads, along with its scaling, when resources are reloaded.
@ApiStatus.Internal
public final class GuiSpriteTextures {
    private static final Logger LOGGER = LogUtils.getLogger();
    // Never registered, so that getting it back means nothing is registered under a name
    private static final AbstractTexture ABSENT = new SimpleTexture(ResourceLocation.fromNamespaceAndPath(ModAssemblerConstants.MOD_ID, "absent"));

    private GuiSpriteTextures() {}

    public record Loaded(ResourceLocation texture, GuiSpriteScaling scaling) {}

    public static Loaded get(TextureManager textures, ResourceLocation sprite) {
        // Kept apart from the texture of the file itself, which others may have loaded
        ResourceLocation name = sprite.withPrefix("mod_assembler_gui_sprite/");

        if (textures.getTexture(name, ABSENT) == ABSENT) {
            textures.register(name, new SpriteTexture(sprite.withPath("textures/gui/sprites/" + sprite.getPath()
                    + ".png")));
        }

        // A sprite that failed to load has been replaced by the missing texture
        GuiSpriteScaling scaling = textures.getTexture(name, ABSENT) instanceof SpriteTexture loaded
                ? loaded.scaling
                : GuiSpriteScaling.DEFAULT;

        return new Loaded(name, scaling);
    }

    private static final class SpriteTexture extends SimpleTexture {
        private GuiSpriteScaling scaling = GuiSpriteScaling.DEFAULT;

        private SpriteTexture(ResourceLocation file) {
            super(file);
        }

        @Override
        public void load(ResourceManager resources) throws IOException {
            super.load(resources);

            try {
                scaling = resources.getResourceOrThrow(location)
                        .metadata()
                        .getSection(GuiMetadataSection.TYPE)
                        .orElse(GuiMetadataSection.DEFAULT)
                        .scaling();
            } catch (RuntimeException e) {
                LOGGER.warn("Failed reading metadata of: {}", location, e);
                scaling = GuiSpriteScaling.DEFAULT;
            }
        }
    }
}
*///?}
