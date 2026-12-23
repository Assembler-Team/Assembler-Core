package com.macuguita.assembler_core.testmod.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import com.macuguita.assembler_core.client.api.ImGuiScaling;
import com.macuguita.assembler_core.client.api.ImGuiScreen;
import com.macuguita.assembler_core.client.api.render.ImGuiEntityView;
import com.macuguita.assembler_core.client.api.render.ImGuiSprite;
import com.macuguita.assembler_core.client.api.render.ImGuiText;
import com.macuguita.assembler_core.client.api.widget.ImGuiWidgets;
import com.macuguita.assembler_core.testmod.Screens;
import com.macuguita.imgui.ImDrawList;
import com.macuguita.imgui.ImGui;
import com.macuguita.imgui.flag.ImGuiCond;
import com.macuguita.imgui.flag.ImGuiWindowFlags;
import com.macuguita.imgui.type.ImFloat;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
//? if >=26.1 {
/*import net.minecraft.network.chat.FontDescription;
*///?}

/**
 * An NPC dialog box laid out in Minecraft's GUI units: a themed panel, an entity portrait and Minecraft text.
 */
public final class DialogDemoScreen extends ImGuiScreen {
    // A GUI sprite: textures/gui/sprites/panel.png, sliced as its .mcmeta says
    private static final ImGuiSprite PANEL =
            ImGuiSprite.of(ResourceLocation.fromNamespaceAndPath("assembler_core_testmod", "panel"));
    private static final ResourceLocation ICONS = ResourceLocation.fromNamespaceAndPath("assembler_core_testmod", "icons");
    private static final ResourceLocation ENCHANTING = ResourceLocation.fromNamespaceAndPath("minecraft", "alt");
    private static final float MAX_WIDTH = 320.0F;
    private static final float HEIGHT = 84.0F;
    private static final float MARGIN = 8.0F;
    private static final float PORTRAIT = 56.0F;
    private static final float SHADOW_OFFSET = 3.0F;
    private static final float SHADOW_OPACITY = 0.4F;
    // Far more text than a screen like this needs, to show that unchanging lines cost little
    private static final List<Component> LABELS = IntStream.rangeClosed(1, 600)
            .<Component>mapToObj(index -> Component.literal("Villager number " + index))
            .toList();
    private static final float LABEL_WIDTH = 100.0F;
    private static final float LABEL_HEIGHT = 10.0F;

    private final Screen parent;
    private final ImFloat yaw = new ImFloat(0.0F);
    private final ImFloat textScale = new ImFloat(1.0F);
    private final ImFloat opacity = new ImFloat(1.0F);
    private boolean helmet;
    private boolean manyLabels;
    private int subject;

    public DialogDemoScreen(Screen parent) {
        super(Component.translatable("screen.assembler_core_testmod.dialog"));
        this.parent = parent;
    }

    @Override
    public void renderImGui() {
        LocalPlayer player = Minecraft.getInstance().player;

        if (player == null) return;

        List<LivingEntity> subjects = subjects(player);
        LivingEntity shown = subjects.get(Math.floorMod(subject, subjects.size()));
        controls(shown);
        dialog(shown);

        if (manyLabels) labels();
    }

    @Override
    public void onClose() {
        Screens.open(parent);
    }

    private static List<LivingEntity> subjects(LocalPlayer player) {
        List<LivingEntity> subjects = new ArrayList<>();
        subjects.add(player);

        if (Minecraft.getInstance().level != null) {
            for (Entity entity : Minecraft.getInstance().level.entitiesForRendering()) {
                if (entity != player && entity instanceof LivingEntity living) subjects.add(living);
            }
        }

        return subjects;
    }

    private void controls(LivingEntity shown) {
        ImGui.setNextWindowPos(MARGIN, MARGIN, ImGuiCond.FirstUseEver);

        if (ImGui.begin("Dialog settings", ImGuiWindowFlags.AlwaysAutoResize)) {
            if (ImGui.button("Next entity")) subject++;

            ImGui.sameLine();
            ImGui.text(shown.getType().getDescription().getString());
            ImGuiWidgets.slider(Component.literal("Turn"), yaw, -180.0F, 180.0F, "%.0f");
            ImGuiWidgets.slider(Component.literal("Text scale"), textScale, 0.5F, 3.0F, "%.2f");
            ImGuiWidgets.slider(Component.literal("Opacity"), opacity, 0.0F, 1.0F, "%.2f");

            if (ImGui.checkbox("Try on a helmet", helmet)) helmet = !helmet;

            if (ImGui.checkbox("Many labels", manyLabels)) manyLabels = !manyLabels;

            if (ImGui.button("Back")) onClose();
        }

        ImGui.end();
    }

    private void dialog(LivingEntity shown) {
        float unit = ImGuiScaling.guiPixel();
        float width = Math.min(ImGuiScaling.toImGui(MAX_WIDTH), ImGui.getIO().getDisplaySizeX() - 2.0F * MARGIN * unit);
        float height = HEIGHT * unit;

        if (width <= 0.0F || height <= 0.0F) return;

        float x = (ImGui.getIO().getDisplaySizeX() - width) / 2.0F;
        float y = ImGui.getIO().getDisplaySizeY() - height - MARGIN * unit;
        ImDrawList drawList = ImGui.getBackgroundDrawList();
        PANEL.withColor(0x000000)
                .withAlpha(SHADOW_OPACITY * opacity.get())
                .draw(drawList, x + SHADOW_OFFSET * unit, y + SHADOW_OFFSET * unit, width, height);
        PANEL.withAlpha(opacity.get()).draw(drawList, x, y, width, height);

        float portrait = PORTRAIT * unit;
        portrait(drawList, shown, x + MARGIN * unit, y + MARGIN * unit, portrait, height - 2.0F * MARGIN * unit);

        float textX = x + portrait + 2.0F * MARGIN * unit;
        float textWidth = Math.max(1.0F, x + width - textX - MARGIN * unit);
        ImGuiText name = ImGuiText.of(shown.getDisplayName()).withShadow().withColor(0xFFD84D)
                .withAlpha(opacity.get());
        name.draw(drawList, textX, y + MARGIN * unit);
        ImGuiText.of(speech())
                .withShadow()
                .withAlpha(opacity.get())
                .withScale(textScale.get())
                .wrapped(textWidth)
                .withLineHeight(11.0F)
                .draw(drawList, textX, y + MARGIN * unit + name.height() + 4.0F * unit);
    }

    private void portrait(ImDrawList drawList, LivingEntity shown, float x, float y, float width, float height) {
        ItemStack worn = helmet ? shown.getItemBySlot(EquipmentSlot.HEAD) : ItemStack.EMPTY;

        // The view captures the entity as it is drawn, so this does not outlive the picture
        if (helmet) shown.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));

        try {
            ImGuiEntityView.of(shown)
                    .withYaw(yaw.get())
                    .withAlpha(opacity.get())
                    .lookingAt(ImGui.getMousePosX(), ImGui.getMousePosY())
                    .draw(drawList, x, y, width, height);
        } finally {
            if (helmet) shown.setItemSlot(EquipmentSlot.HEAD, worn);
        }
    }

    // Columns of half size text, over everything else
    private static void labels() {
        float unit = ImGuiScaling.guiPixel();
        float width = LABEL_WIDTH / 2.0F * unit;
        float height = LABEL_HEIGHT / 2.0F * unit;
        int rows = Math.max(1, (int) (ImGui.getIO().getDisplaySizeY() / height));
        ImDrawList drawList = ImGui.getForegroundDrawList();

        for (int i = 0; i < LABELS.size(); i++) {
            int column = i / rows;
            float x = ImGui.getIO().getDisplaySizeX() - (column + 1) * width;
            ImGuiText.of(LABELS.get(i)).withScale(0.5F).withShadow().draw(drawList, x, i % rows * height);
        }
    }

    private static Component speech() {
        return Component.literal("Hello there! This is ")
                .append(Component.literal("Minecraft's own text").withStyle(ChatFormatting.AQUA))
                .append(", so it can be ")
                .append(Component.literal("bold").withStyle(ChatFormatting.BOLD))
                .append(", ")
                .append(Component.literal("italic").withStyle(ChatFormatting.ITALIC))
                .append(", ")
                .append(Component.literal("secret").withStyle(ChatFormatting.OBFUSCATED))
                .append(" or written in ")
                .append(Component.literal("runes").withStyle(font(ENCHANTING)))
                .append(". Resource pack icons work too: ")
                .append(Component.literal("\ue000").withStyle(font(ICONS)));
    }

    private static Style font(ResourceLocation id) {
        //? if >=26.1 {
        /*return Style.EMPTY.withFont(new FontDescription.Resource(id));
        *///?} else {
        return Style.EMPTY.withFont(id);
        //?}
    }
}
