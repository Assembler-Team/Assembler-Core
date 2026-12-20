package com.macuguita.assembler_core.client.impl.render;

import java.util.Optional;

import com.macuguita.assembler_core.client.api.render.ImGuiTexture;
import com.macuguita.assembler_core.client.impl.GuiScales;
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
public final class ItemPainter {
    private static final int MAX_ITEM_PIXELS = 256;

    //? if >=26.1 {
    /*private static final ItemStackRenderState RENDER_STATE = new ItemStackRenderState();
    *///?}

    private ItemPainter() {}

    public static Optional<ImGuiTexture> request(ItemStack stack, float size) {
        if (stack.isEmpty()) return Optional.empty();

        float scale = GuiScales.framebufferScale();
        int pixels = Math.max(1, Math.min(MAX_ITEM_PIXELS, Math.round(size * scale)));
        ItemStack snapshot = stack.copy();

        return RenderAtlas.queue(pixels, pixels, canvas -> paint(snapshot, canvas));
    }

    //? if >=26.1 {
    /*private static void paint(ItemStack stack, RenderAtlas.Canvas canvas) {
        Minecraft mc = Minecraft.getInstance();
        int pixels = canvas.width();
        mc.getItemModelResolver().updateForTopItem(RENDER_STATE, stack, ItemDisplayContext.GUI, mc.level, mc.player, 0);

        canvas.pose().translate(canvas.x() + pixels / 2.0F, canvas.y() + pixels / 2.0F, 0.0F);
        canvas.pose().scale(pixels, -pixels, pixels);
        mc.gameRenderer.getLighting().setupFor(RENDER_STATE.usesBlockLight()
                ? Lighting.Entry.ITEMS_3D
                : Lighting.Entry.ITEMS_FLAT);
        RENDER_STATE.submit(canvas.pose(), canvas.submits(), RenderAtlas.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, 0);
    }
    *///?} else {
    private static void paint(ItemStack stack, RenderAtlas.Canvas canvas) {
        float scale = canvas.width() / 16.0F;
        canvas.graphics().pose().translate(canvas.x(), canvas.y(), 0.0F);
        canvas.graphics().pose().scale(scale, scale, scale);
        canvas.graphics().renderItem(stack, 0, 0);
    }
    //?}
}
