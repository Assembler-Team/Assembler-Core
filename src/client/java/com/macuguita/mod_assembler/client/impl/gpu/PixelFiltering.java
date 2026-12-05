package com.macuguita.mod_assembler.client.impl.gpu;

//? if >=26.1 && <26.4 {
/*import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import org.jetbrains.annotations.ApiStatus;
import org.lwjgl.opengl.GL11;

// Since 26.1, Minecraft samples textures through sampler objects and leaves the textures' own filtering at OpenGL's
// smooth default, which Dear ImGui would use. The textures shown in a frame are switched to unsmoothed filtering while
// ImGui is drawn, and switched back afterwards.
@ApiStatus.Internal
final class PixelFiltering {
    private static final IntSet SEEN = new IntOpenHashSet();
    private static final IntArrayList TEXTURES = new IntArrayList();
    private static final IntArrayList MIN_FILTERS = new IntArrayList();
    private static final IntArrayList MAG_FILTERS = new IntArrayList();

    private PixelFiltering() {}

    static void clear() {
        SEEN.clear();
        TEXTURES.clear();
        MIN_FILTERS.clear();
        MAG_FILTERS.clear();
    }

    static void add(int texture) {
        if (SEEN.add(texture)) TEXTURES.add(texture);
    }

    static void apply() {
        if (TEXTURES.isEmpty()) return;

        MIN_FILTERS.clear();
        MAG_FILTERS.clear();
        int previousTexture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);

        for (int i = 0; i < TEXTURES.size(); i++) {
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, TEXTURES.getInt(i));
            MIN_FILTERS.add(GL11.glGetTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER));
            MAG_FILTERS.add(GL11.glGetTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER));
            setFilters(GL11.GL_NEAREST, GL11.GL_NEAREST);
        }

        GL11.glBindTexture(GL11.GL_TEXTURE_2D, previousTexture);
    }

    static void restore() {
        if (TEXTURES.isEmpty() || MIN_FILTERS.size() < TEXTURES.size()) return;

        int previousTexture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);

        for (int i = 0; i < TEXTURES.size(); i++) {
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, TEXTURES.getInt(i));
            setFilters(MIN_FILTERS.getInt(i), MAG_FILTERS.getInt(i));
        }

        GL11.glBindTexture(GL11.GL_TEXTURE_2D, previousTexture);
    }

    private static void setFilters(int min, int mag) {
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, min);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, mag);
    }
}
*///?}
