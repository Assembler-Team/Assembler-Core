package com.macuguita.assembler_core.client.impl.render;

import com.macuguita.assembler_core.client.api.render.ImGuiText;
import com.macuguita.assembler_core.client.impl.GuiScales;
import com.macuguita.assembler_core.client.impl.ImGuiBackend;
import com.macuguita.assembler_core.client.impl.texture.MinecraftTextures;
import com.macuguita.imgui.ImDrawList;
import com.macuguita.imgui.ImGui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.Nullable;
//? if >=26.1 {
/*import net.minecraft.network.chat.FontDescription;
*///?}

/**
 * The durability bar, use cooldown and count of an item, laid out as in Minecraft's inventory. They are drawn with
 * ImGui, as since 26.1 Minecraft cannot draw them outside its own GUI pass.
 */
@ApiStatus.Internal
public final class ItemDecorations {
    private static final ResourceLocation FONT = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/font/ascii.png");
    // Colors are in ImGui's order: alpha, blue, green, red
    private static final int BLACK = 0xFF000000;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int TEXT_SHADOW = 0xFF3F3F3F;
    private static final int COOLDOWN = 0x7FFFFFFF;
    // Items are 16 pixels wide, and the font texture is a grid of 16 by 16 characters
    private static final float ITEM_PIXELS = 16.0F;
    private static final int FONT_COLUMNS = 16;
    private static final float GLYPH_PIXELS = 8.0F;
    // All digits are equally wide
    private static final float DIGIT_ADVANCE = 6.0F;

    private ItemDecorations() {}

    public static void draw(ImDrawList drawList, ItemStack stack, float x, float y, float size,
            @Nullable ResourceLocation countFont) {
        // One pixel of the item
        float unit = size / ITEM_PIXELS;

        if (stack.isBarVisible()) {
            float left = x + 2.0F * unit;
            float top = y + 13.0F * unit;
            int rgb = stack.getBarColor();
            int color = BLACK | (rgb & 0x0000FF) << 16 | rgb & 0x00FF00 | (rgb & 0xFF0000) >> 16;
            drawList.addRectFilled(left, top, left + 13.0F * unit, top + 2.0F * unit, BLACK);
            drawList.addRectFilled(left, top, left + stack.getBarWidth() * unit, top + unit, color);
        }

        float cooldown = cooldown(stack);

        if (cooldown > 0.0F) {
            float top = y + (float) Math.floor(ITEM_PIXELS * (1.0F - cooldown)) * unit;
            float bottom = top + (float) Math.ceil(ITEM_PIXELS * cooldown) * unit;
            drawList.addRectFilled(x, top, x + size, bottom, COOLDOWN);
        }

        if (stack.getCount() != 1) {
            if (countFont != null) {
                countWithFont(drawList, stack.getCount(), x + 17.0F * unit, y + 9.0F * unit, unit, countFont);
            } else {
                count(drawList, stack.getCount(), x + 17.0F * unit, y + 9.0F * unit, unit);
            }
        }
    }

    private static void countWithFont(ImDrawList drawList, int count, float right, float top, float unit,
            ResourceLocation fontId) {
        float scale = unit / GuiScales.guiPixel();
        float alpha = Math.max(0.0F, Math.min(1.0F, ImGui.getStyle().getAlpha()));
        ImGuiText text = ImGuiText.of(Component.literal(String.valueOf(count)).withStyle(fontStyle(fontId)))
                .withShadow()
                .withScale(scale)
                .withAlpha(alpha);
        text.draw(drawList, right - text.width(), top);
    }

    private static Style fontStyle(ResourceLocation fontId) {
        //? if >=26.1 {
        /*return Style.EMPTY.withFont(new FontDescription.Resource(fontId));
        *///?} else {
        return Style.EMPTY.withFont(fontId);
        //?}
    }

    private static float cooldown(ItemStack stack) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;

        if (player == null) return 0.0F;

        //? if >=26.1 {
        /*return player.getCooldowns().getCooldownPercent(stack, ImGuiBackend.partialTick(mc));
        *///?} else {
        return player.getCooldowns().getCooldownPercent(stack.getItem(), ImGuiBackend.partialTick(mc));
        //?}
    }

    // Right aligned, with the digits of Minecraft's font, from the last one to the first
    private static void count(ImDrawList drawList, int count, float right, float top, float unit) {
        long font = MinecraftTextures.id(FONT);
        float x = right;
        boolean negative = count < 0;
        long rest = Math.abs((long) count);

        do {
            x -= DIGIT_ADVANCE * unit;
            char digit = (char) ('0' + rest % 10L);
            glyph(drawList, font, digit, x + unit, top + unit, unit, TEXT_SHADOW);
            glyph(drawList, font, digit, x, top, unit, WHITE);
            rest /= 10L;
        } while (rest > 0L);

        if (negative) {
            x -= DIGIT_ADVANCE * unit;
            glyph(drawList, font, '-', x + unit, top + unit, unit, TEXT_SHADOW);
            glyph(drawList, font, '-', x, top, unit, WHITE);
        }
    }

    private static void glyph(ImDrawList drawList, long font, char character, float x, float y, float unit, int color) {
        float u = (float) (character % FONT_COLUMNS) / FONT_COLUMNS;
        float v = (float) (character / FONT_COLUMNS) / FONT_COLUMNS;
        float size = GLYPH_PIXELS * unit;
        drawList.addImage(font, x, y, x + size, y + size, u, v, u + 1.0F / FONT_COLUMNS, v + 1.0F / FONT_COLUMNS,
                color);
    }
}
