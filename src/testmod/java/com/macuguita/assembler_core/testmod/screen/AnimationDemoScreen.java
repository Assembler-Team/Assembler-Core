package com.macuguita.assembler_core.testmod.screen;

import com.macuguita.assembler_core.api.text.TextEffect;
import com.macuguita.assembler_core.api.text.TextEffects;
import com.macuguita.assembler_core.client.api.ImGuiScaling;
import com.macuguita.assembler_core.client.api.ImGuiScreen;
import com.macuguita.assembler_core.client.api.KeyIcons;
import com.macuguita.assembler_core.client.api.anim.AnimatedFloat;
import com.macuguita.assembler_core.client.api.anim.Easing;
import com.macuguita.assembler_core.client.api.anim.SmoothScroll;
import com.macuguita.assembler_core.client.api.anim.Tween;
import com.macuguita.assembler_core.client.api.render.ImGuiItems;
import com.macuguita.assembler_core.client.api.render.ImGuiSprite;
import com.macuguita.assembler_core.client.api.render.ImGuiText;
import com.macuguita.assembler_core.client.api.render.ImGuiTexture;
import com.macuguita.assembler_core.client.api.render.ImGuiTextures;
import com.macuguita.assembler_core.client.api.theme.ImGuiTheme;
import com.macuguita.assembler_core.client.api.widget.ImGuiButton;
import com.macuguita.assembler_core.client.api.widget.ImGuiPanel;
import com.macuguita.assembler_core.client.api.widget.ImGuiWidgets;
import com.macuguita.assembler_core.testmod.DemoItems;
import com.macuguita.assembler_core.testmod.Screens;
import com.macuguita.imgui.ImDrawList;
import com.macuguita.imgui.ImGui;
import com.macuguita.imgui.flag.ImGuiCond;
import com.macuguita.imgui.flag.ImGuiWindowFlags;
import com.macuguita.imgui.type.ImBoolean;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Showcases animation primitives, rotated textures, smooth scrolling, scrolling/zoomed text, ImGuiText tooltips,
 * collapsible sections and custom item count fonts.
 */
public final class AnimationDemoScreen extends ImGuiScreen {
    private static final float MARGIN = 8.0F;
    private static final float PANEL_WIDTH = 220.0F;
    private static final ResourceLocation DIAMOND =
            ResourceLocation.fromNamespaceAndPath("minecraft", "textures/item/diamond.png");
    private static final ResourceLocation PANEL_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("assembler_core_testmod", "textures/gui/sprites/panel.png");
    private static final ResourceLocation TITLE_FONT =
            ResourceLocation.fromNamespaceAndPath("assembler_core", "title");

    private final Screen parent;
    private final AnimatedFloat lidAngle = AnimatedFloat.of(0.0F, 16.0F);
    private final AnimatedFloat textZoom = AnimatedFloat.of(1.0F, 14.0F);
    private final Tween cardMorph = Tween.of(0.0F, 1.0F, 0.35F, Easing.QUINT_OUT);
    private final SmoothScroll listScroll = SmoothScroll.create();
    private final ImBoolean animSection = new ImBoolean(true);
    private final ImBoolean scrollSection = new ImBoolean(true);
    private boolean lidOpen;
    private boolean zoomedIn;

    public AnimationDemoScreen(Screen parent) {
        super(Component.translatable("screen.assembler_core_testmod.animations"));
        this.parent = parent;
    }

    @Override
    public ImGuiTheme theme() {
        return ImGuiTheme.assembler();
    }

    @Override
    public void renderImGui() {
        float unit = ImGuiScaling.guiPixel();
        ImGui.setNextWindowPos(MARGIN * unit, MARGIN * unit, ImGuiCond.Appearing);
        ImGui.setNextWindowSize(PANEL_WIDTH * unit, 0.0F, ImGuiCond.Always);

        if (ImGuiPanel.LIGHT.begin("Animations", ImGuiWindowFlags.AlwaysAutoResize)) {
            ImGuiWidgets.title(Component.literal("ANIMATION AND UI PRIMITIVES DEMO"), (PANEL_WIDTH - 16.0F) * unit);

            if (ImGuiWidgets.section(Component.literal("Motion & Rotation"), animSection)) {
                motionSection(unit);
            }

            if (ImGuiWidgets.section(Component.literal("Smooth Scroll"), scrollSection)) {
                scrollSection(unit);
            }

            if (ImGuiButton.of(Component.translatable("gui.back")).filled().submit()) onClose();
        }

        ImGuiPanel.LIGHT.end();
    }

    private void motionSection(float unit) {
        if (ImGuiButton.of(Component.literal(lidOpen ? "Close hinge" : "Open hinge")).submit()) {
            lidOpen = !lidOpen;
            lidAngle.setTarget(lidOpen ? (float) Math.toRadians(-35.0) : 0.0F);
        }

        if (ImGui.isItemHovered()) {
            ImGuiWidgets.tooltip(
                    Component.literal("Rotates using ")
                            .append(Component.literal("drawRotated").withStyle(ChatFormatting.AQUA)),
                    Component.literal("Shortcut example: ").append(KeyIcons.control()).append(" + ")
                            .append(KeyIcons.of("R")));
        }

        ImGui.sameLine();

        if (ImGuiButton.of(Component.literal("Morph tween")).submit()) cardMorph.reverse();

        ImGui.sameLine();

        if (ImGuiButton.of(Component.literal(zoomedIn ? "Zoom 1x" : "Zoom 1.6x")).submit()) {
            zoomedIn = !zoomedIn;
            textZoom.setTarget(zoomedIn ? 1.6F : 1.0F);
        }

        float angle = lidAngle.update();
        float morph = cardMorph.update();
        float zoom = textZoom.updateLog();

        // Hinged rotation preview + morphed arbitrary-texture sprite + custom item count font
        float boxHeight = 36.0F * unit;
        float x = ImGui.getCursorScreenPosX();
        float y = ImGui.getCursorScreenPosY();
        ImGui.dummy((PANEL_WIDTH - 16.0F) * unit, boxHeight);
        ImDrawList drawList = ImGui.getWindowDrawList();

        ImGuiTexture diamond = ImGuiTextures.of(DIAMOND);
        diamond.drawRotated(drawList, x + 6.0F * unit, y + 8.0F * unit, 20.0F * unit, 20.0F * unit,
                0.15F, 0.85F, angle);

        float cardWidth = Math.max(12.0F, 90.0F * morph) * unit;
        float cardHeight = Math.max(12.0F, 28.0F * morph) * unit;
        ImGuiSprite panelSprite = ImGuiSprite.ofTexture(PANEL_TEXTURE);
        panelSprite.draw(drawList, x + 38.0F * unit, y + 4.0F * unit, cardWidth, cardHeight);

        if (DemoItems.areComponentsBound()) {
            ItemStack stack = DemoItems.stack(Items.EMERALD);
            stack.setCount(42);
            ImGuiItems.draw(drawList, stack, x + 140.0F * unit, y + 10.0F * unit, 16.0F * unit, TITLE_FONT);
        }

        Style waveStyle = TextEffect.apply(Style.EMPTY.withColor(ChatFormatting.DARK_BLUE), TextEffects.WAVE);
        ImGuiText.of(Component.literal("Zoomed text (GPU scale, cached)").setStyle(waveStyle))
                .withZoom(zoom)
                .scrolling((PANEL_WIDTH - 16.0F) * unit)
                .submit();
    }

    private void scrollSection(float unit) {
        if (ImGui.beginChild("smooth_list", (PANEL_WIDTH - 16.0F) * unit, 72.0F * unit, true,
                ImGuiWindowFlags.NoScrollWithMouse)) {
            listScroll.apply();

            for (int i = 1; i <= 25; i++) {
                ImGuiWidgets.label(Component.literal("Smooth item #" + i));
            }
        }

        ImGui.endChild();
    }

    @Override
    public void onClose() {
        Screens.open(parent);
    }
}
