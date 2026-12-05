package com.macuguita.mod_assembler.client.impl.game;

import java.util.Optional;

import com.macuguita.mod_assembler.client.api.render.ImGuiTexture;
import com.macuguita.mod_assembler.client.impl.render.ImGuiRenderAtlas;
import imgui.ImGui;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.ApiStatus;
//? if >=26.1 {
/*import com.mojang.blaze3d.platform.Lighting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
*///?}

/**
 * Paints item models into the render atlas. Render thread only.
 */
@ApiStatus.Internal
public final class ImGuiItemRenderer {
    private static final int MAX_ITEM_PIXELS = 256;

    //? if >=26.1 {
    /*private static final ItemStackRenderState RENDER_STATE = new ItemStackRenderState();
    *///?}

    private ImGuiItemRenderer() {}

    public static Optional<ImGuiTexture> request(ItemStack stack, float size) {
        if (stack.isEmpty()) return Optional.empty();

        float scale = ImGui.getIO().getDisplayFramebufferScaleX();
        int pixels = Math.max(1, Math.min(MAX_ITEM_PIXELS, Math.round(size * scale)));

        return ImGuiRenderAtlas.queue(pixels, pixels, canvas -> paint(stack, canvas));
    }

    //? if >=26.1 {
    /*private static void paint(ItemStack stack, ImGuiRenderAtlas.Canvas canvas) {
        Minecraft mc = Minecraft.getInstance();
        int pixels = canvas.width();
        mc.getItemModelResolver().updateForTopItem(RENDER_STATE, stack, ItemDisplayContext.GUI, mc.level, mc.player, 0);

        canvas.pose().translate(canvas.x() + pixels / 2.0F, canvas.y() + pixels / 2.0F, 0.0F);
        canvas.pose().scale(pixels, -pixels, pixels);
        //? if >=26.4 {
        /^Lighting lighting = mc.gameRenderer.lighting();
        ^///?} else {
        Lighting lighting = mc.gameRenderer.getLighting();
        //?}
        lighting.setupFor(RENDER_STATE.usesBlockLight() ? Lighting.Entry.ITEMS_3D : Lighting.Entry.ITEMS_FLAT);
        RENDER_STATE.submit(canvas.pose(), canvas.submits(), ImGuiRenderAtlas.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, 0);
    }
    *///?} else {
    private static void paint(ItemStack stack, ImGuiRenderAtlas.Canvas canvas) {
        float scale = canvas.width() / 16.0F;
        canvas.graphics().pose().translate(canvas.x(), canvas.y(), 0.0F);
        canvas.graphics().pose().scale(scale, scale, scale);
        canvas.graphics().renderItem(stack, 0, 0);
    }
    //?}
}
