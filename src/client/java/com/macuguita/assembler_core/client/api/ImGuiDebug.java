package com.macuguita.assembler_core.client.api;

import java.util.List;
import java.util.Optional;

import com.macuguita.assembler_core.client.api.render.ImGuiTexture;
import com.macuguita.assembler_core.client.impl.ImGuiBackend;
import com.macuguita.assembler_core.client.impl.render.RenderAtlas;
import com.macuguita.assembler_core.client.impl.text.TextCache;
import com.macuguita.imgui.ImGui;

/**
 * Shows what the library keeps on the graphics card, for mods hunting rendering problems.
 *
 * <p>Usage, inside {@link ImGuiScreen#renderImGui()} or {@link ImGuiHudEvents#RENDER}, every frame:
 * <pre>
 * 1. begin a window
 * 2. ImGuiDebug.atlases()
 * 3. end the window
 * </pre>
 */
public final class ImGuiDebug {
    private ImGuiDebug() {}

    /**
     * Submits a tab bar with the textures things are rendered into: the atlas of items, entities and new text, and the
     * pages that keep text between frames. Each tab fills the available width. The atlas holds what was rendered into
     * it in the previous frame.
     *
     * @throws IllegalStateException if called outside an ImGui frame
     */
    public static void atlases() {
        ImGuiBackend.requireFrame();

        if (!ImGui.beginTabBar("##assembler_core_atlases")) return;

        if (ImGui.beginTabItem("Render atlas")) {
            Optional<ImGuiTexture> atlas = RenderAtlas.texture();

            if (atlas.isPresent()) {
                show(atlas.get(), RenderAtlas.size() + "x" + RenderAtlas.size());
            } else {
                ImGui.text("Nothing has been rendered yet.");
            }

            ImGui.endTabItem();
        }

        if (ImGui.beginTabItem("Text cache")) {
            List<ImGuiTexture> pages = TextCache.pageTextures();

            if (pages.isEmpty()) ImGui.text("No text is cached.");

            for (int i = 0; i < pages.size(); i++) {
                show(pages.get(i), "Page " + (i + 1) + " of " + pages.size());
            }

            ImGui.endTabItem();
        }

        ImGui.endTabBar();
    }

    private static void show(ImGuiTexture texture, String caption) {
        ImGui.text(caption);
        float side = Math.max(1.0F, ImGui.getContentRegionAvailX());
        texture.image(side, side);
    }
}
