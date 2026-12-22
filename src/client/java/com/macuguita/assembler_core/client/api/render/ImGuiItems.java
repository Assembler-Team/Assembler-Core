package com.macuguita.assembler_core.client.api.render;

import java.util.Objects;
import java.util.Optional;

import com.macuguita.assembler_core.client.api.ImGuiHudEvents;
import com.macuguita.assembler_core.client.api.ImGuiScreen;
import com.macuguita.assembler_core.client.api.widget.ImGuiWidgets;
import com.macuguita.assembler_core.client.impl.Checks;
import com.macuguita.assembler_core.client.impl.ImGuiBackend;
import com.macuguita.assembler_core.client.impl.Tints;
import com.macuguita.assembler_core.client.impl.render.ItemDecorations;
import com.macuguita.assembler_core.client.impl.render.ItemPainter;
import com.macuguita.imgui.ImDrawList;
import com.macuguita.imgui.ImGui;
import com.macuguita.imgui.flag.ImGuiCol;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Contract;
import org.jspecify.annotations.Nullable;

/**
 * Draws Minecraft item stacks with Dear ImGui, as they look in an inventory: the item or block model, its enchantment
 * glint, the stack count, the durability bar and the use cooldown.
 *
 * <p>Usage, inside {@link ImGuiScreen#renderImGui()} or {@link ImGuiHudEvents#RENDER}, every frame:
 * <pre>
 * 1. show a stack: ImGuiItems.image(stack, size), or ImGuiItems.button(id, stack, size) to make it clickable
 * 2. if ImGui.isItemHovered(): ImGuiItems.tooltip(stack)
 * </pre>
 *
 * <p>Items are rendered by Minecraft into a texture at the resolution they are shown in, at the end of the frame. A
 * size that is a multiple of 16 keeps pixels even. Only so much fits into one frame, shared with {@link ImGuiText} and
 * {@link ImGuiEntityView}; what does not fit is left out, until more room is made for the next frame. Submit only the
 * visible part of long lists, for example with {@link com.macuguita.imgui.ImGuiListClipper}. Item stacks need the game's registries,
 * so show them while a world is loaded.
 *
 * <p>All methods must be called on the render thread, inside an ImGui frame.
 */
public final class ImGuiItems {
    private ImGuiItems() {}

    /**
     * Gets the picture of an item, without count, durability bar or cooldown. The result is only valid in the current
     * frame.
     *
     * @param stack the item stack
     * @param size the width and height it will be shown at, in ImGui coordinates, which decides its resolution
     * @return the picture, or empty if the stack is empty or no more items fit into this frame
     * @throws IllegalArgumentException if the size is not positive
     * @throws IllegalStateException if called outside an ImGui frame
     */
    public static Optional<ImGuiTexture> icon(ItemStack stack, float size) {
        validate(stack, size);

        return ItemPainter.request(stack, size);
    }

    /**
     * Adds an item as it looks in an inventory to a draw list, without submitting a widget.
     *
     * @param drawList the draw list to add to
     * @param stack the item stack; nothing is added if it is empty
     * @param x the left edge in screen coordinates
     * @param y the top edge in screen coordinates
     * @param size the width and height in ImGui coordinates
     * @throws IllegalArgumentException if the size is not positive
     * @throws IllegalStateException if called outside an ImGui frame
     */
    @Contract(mutates = "param1")
    public static void draw(ImDrawList drawList, ItemStack stack, float x, float y, float size) {
        drawWithCountFont(drawList, stack, x, y, size, null);
    }

    /**
     * Like {@link #draw(ImDrawList, ItemStack, float, float, float)}, drawing the stack count in a Minecraft font of
     * your choice (such as a custom dialog or theme font).
     *
     * @param drawList  the draw list to add to
     * @param stack     the item stack; nothing is added if it is empty
     * @param x         the left edge in screen coordinates
     * @param y         the top edge in screen coordinates
     * @param size      the width and height in ImGui coordinates
     * @param countFont the identifier of the Minecraft font for the stack count
     * @throws IllegalArgumentException if the size is not positive
     * @throws IllegalStateException    if called outside an ImGui frame
     */
    @Contract(mutates = "param1")
    public static void draw(ImDrawList drawList, ItemStack stack, float x, float y, float size,
            ResourceLocation countFont) {
        Objects.requireNonNull(countFont, "countFont");

        drawWithCountFont(drawList, stack, x, y, size, countFont);
    }

    private static void drawWithCountFont(ImDrawList drawList, ItemStack stack, float x, float y, float size,
            @Nullable ResourceLocation countFont) {
        Objects.requireNonNull(drawList, "drawList");
        validate(stack, size);

        if (stack.isEmpty()) return;

        Optional<ImGuiTexture> icon = ItemPainter.request(stack, size);

        if (icon.isPresent()) {
            float alpha = Math.max(0.0F, Math.min(1.0F, ImGui.getStyle().getAlpha()));
            icon.get().draw(drawList, x, y, size, size, Tints.opacity(alpha));
            ItemDecorations.draw(drawList, stack, x, y, size, countFont);
        }
    }

    /**
     * Submits a widget showing an item as it looks in an inventory. An empty stack leaves the space blank.
     *
     * @param stack the item stack
     * @param size the width and height in ImGui coordinates
     * @throws IllegalArgumentException if the size is not positive
     * @throws IllegalStateException if called outside an ImGui frame
     */
    public static void image(ItemStack stack, float size) {
        validate(stack, size);

        float x = ImGui.getCursorScreenPosX();
        float y = ImGui.getCursorScreenPosY();
        ImGui.dummy(size, size);

        // Items scrolled out of view are not worth rendering
        if (ImGui.isItemVisible()) draw(ImGui.getWindowDrawList(), stack, x, y, size);
    }

    /**
     * Submits a button showing an item, like an inventory slot. It is colored like other buttons of the current style
     * and surrounds the item with its frame padding. An empty stack gives an empty slot.
     *
     * @param strId the ImGui identifier of the button
     * @param stack the item stack
     * @param size the width and height of the item in ImGui coordinates
     * @return whether the button was clicked
     * @throws IllegalArgumentException if the size is not positive
     * @throws IllegalStateException if called outside an ImGui frame
     */
    public static boolean button(String strId, ItemStack stack, float size) {
        Objects.requireNonNull(strId, "strId");
        validate(stack, size);

        float paddingX = ImGui.getStyle().getFramePaddingX();
        float paddingY = ImGui.getStyle().getFramePaddingY();
        float x = ImGui.getCursorScreenPosX();
        float y = ImGui.getCursorScreenPosY();
        float width = size + paddingX * 2.0F;
        float height = size + paddingY * 2.0F;
        boolean clicked = ImGui.invisibleButton(strId, width, height);

        if (ImGui.isItemVisible()) {
            int color = ImGuiCol.Button;

            if (ImGui.isItemActive()) {
                color = ImGuiCol.ButtonActive;
            } else if (ImGui.isItemHovered()) {
                color = ImGuiCol.ButtonHovered;
            }

            ImDrawList drawList = ImGui.getWindowDrawList();
            float rounding = ImGui.getStyle().getFrameRounding();
            drawList.addRectFilled(x, y, x + width, y + height, ImGui.getColorU32(color), rounding);
            float border = ImGui.getStyle().getFrameBorderSize();

            if (border > 0.0F) {
                drawList.addRect(x, y, x + width, y + height, ImGui.getColorU32(ImGuiCol.Border), rounding, 0, border);
            }

            draw(drawList, stack, x + paddingX, y + paddingY, size);
        }

        return clicked;
    }

    /**
     * Shows the tooltip Minecraft would show for an item, including lines added by other mods, as an ImGui tooltip
     * rendered with {@link ImGuiText}. Pictures in tooltips, such as the contents of a bundle, are not shown. Nothing
     * is shown for an empty stack.
     *
     * @param stack the item stack
     * @throws IllegalStateException if called outside an ImGui frame
     */
    public static void tooltip(ItemStack stack) {
        Objects.requireNonNull(stack, "stack");
        ImGuiBackend.requireFrame();

        if (stack.isEmpty()) return;

        ImGuiWidgets.tooltip(Screen.getTooltipFromItem(Minecraft.getInstance(), stack));
    }

    private static void validate(ItemStack stack, float size) {
        Objects.requireNonNull(stack, "stack");
        Checks.requirePositive(size, "Item size");
        ImGuiBackend.requireFrame();
    }
}
