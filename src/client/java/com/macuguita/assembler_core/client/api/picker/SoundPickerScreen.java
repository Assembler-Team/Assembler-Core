package com.macuguita.assembler_core.client.api.picker;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Consumer;

import com.macuguita.assembler_core.client.api.anim.SmoothScroll;
import com.macuguita.assembler_core.client.api.render.ImGuiText;
import com.macuguita.assembler_core.client.api.widget.ImGuiWidgets;
import com.macuguita.imgui.ImDrawList;
import com.macuguita.imgui.ImGui;
import com.macuguita.imgui.ImGuiListClipper;
import com.macuguita.imgui.callback.ImListClipperCallback;
import com.macuguita.imgui.flag.ImGuiCol;
import com.macuguita.imgui.flag.ImGuiStyleVar;
import com.macuguita.imgui.flag.ImGuiWindowFlags;
import com.macuguita.imgui.type.ImString;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
//? if >=26.4 {
/*import net.minecraft.core.Holder;
*///?}
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

/**
 * Picks one of the sounds the game knows, from a list that can be searched, each with a button that plays it.
 */
public final class SoundPickerScreen extends ImGuiPickerScreen {
    private static final float LIST_WIDTH = 266.0F;
    private static final float ROW_HEIGHT = 14.0F;
    private static final float PLAY_WIDTH = 14.0F;
    private static final int LIST_BACKGROUND = 0x30000000;
    private static final int HOVER = 0x50FFFFFF;

    private final Consumer<ResourceLocation> onPick;
    private final List<ResourceLocation> all = new ArrayList<>();
    private final ImString search = new ImString(80);
    private final SmoothScroll scroll = SmoothScroll.create();
    private List<ResourceLocation> shown = List.of();

    /**
     * Creates a sound picker.
     *
     * @param parent the screen to go back to
     * @param onPick what to do with the sound picked, once back on the parent
     */
    public SoundPickerScreen(Screen parent, Consumer<ResourceLocation> onPick) {
        super(Component.translatable("assembler_core.sound_picker.title"), parent);
        this.onPick = Objects.requireNonNull(onPick, "onPick");
    }

    /**
     * Plays a sound to the player, as the play buttons of the picker do.
     *
     * @param sound the sound event
     * @param volume from 0 to 1
     * @param pitch 1 for the sound as it is
     */
    public static void preview(ResourceLocation sound, float volume, float pitch) {
        Objects.requireNonNull(sound, "sound");
        //? if >=26.4 {
        /*Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(
                Holder.direct(SoundEvent.createVariableRangeEvent(sound)), pitch, Math.min(1.0F, volume)));
        *///?} else {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(
                SoundEvent.createVariableRangeEvent(sound), pitch, Math.min(1.0F, volume)));
        //?}
    }

    @Override
    protected void init() {
        if (all.isEmpty() && minecraft != null) {
            all.addAll(minecraft.getSoundManager().getAvailableSounds());
            all.sort(Comparator.comparing(ResourceLocation::toString));
        }

        refresh();
    }

    private void refresh() {
        String[] words = search.get().toLowerCase(Locale.ROOT).trim().split("\\s+");
        List<ResourceLocation> result = new ArrayList<>();

        for (ResourceLocation id : all) {
            String text = id.toString();
            boolean match = true;

            for (String word : words) {
                if (!word.isEmpty() && !text.contains(word)) {
                    match = false;
                    break;
                }
            }

            if (match) result.add(id);
        }

        shown = result;
    }

    private static String label(ResourceLocation id) {
        return id.getNamespace().equals("minecraft") ? id.getPath() : id.toString();
    }

    @Override
    protected String windowId() {
        return "##sound_picker";
    }

    @Override
    protected float contentWidth() {
        return LIST_WIDTH;
    }

    @Override
    protected Component titleNote() {
        return Component.literal(Integer.toString(shown.size()));
    }

    @Override
    protected void renderPanel(float unit) {
        float listWidth = LIST_WIDTH * unit;
        float rowHeight = ROW_HEIGHT * unit;
        int visibleRows = clamp((int) ((ImGui.getIO().getDisplaySizeY() / unit - 90.0F) / ROW_HEIGHT), 4, 16);
        int text = textColor();

        if (searchField("sound_search", search)) {
            refresh();
            scroll.reset();
        }

        gap(unit, 2.0F);
        ImGui.pushStyleColor(ImGuiCol.ChildBg, packed(LIST_BACKGROUND));

        if (ImGuiWidgets.beginChild("##sound_list", listWidth, visibleRows * rowHeight,
                ImGuiWindowFlags.NoScrollWithMouse)) {
            scroll.apply();
            // Rows touch each other, so the clipper's row height stays true
            ImGui.pushStyleVar(ImGuiStyleVar.ItemSpacing, 0.0F, 0.0F);

            if (shown.isEmpty()) {
                ImGuiText.of(Component.translatable("assembler_core.sound_picker.nothing")).withColor(text).submit();
            } else {
                float available = ImGui.getContentRegionAvailX();
                ImDrawList drawList = ImGui.getWindowDrawList();
                ImGuiListClipper.forEach(shown.size(), Math.round(rowHeight), new ImListClipperCallback() {
                    @Override
                    public void accept(int index) {
                        row(drawList, shown.get(index), index, available, rowHeight, unit, text);
                    }
                });
            }

            ImGui.popStyleVar();
        }

        ImGuiWidgets.endChild();
        ImGui.popStyleColor();
    }

    private void row(ImDrawList drawList, ResourceLocation id, int index, float width, float height, float unit,
            int text) {
        float playWidth = PLAY_WIDTH * unit;
        float x = ImGui.getCursorScreenPosX();
        float y = ImGui.getCursorScreenPosY();
        ImGui.pushID(index);
        boolean clicked = ImGui.invisibleButton("##sound", width, height);
        boolean hovered = ImGui.isItemHovered();
        boolean onPlay = hovered && ImGui.getMousePosX() < x + playWidth;

        if (hovered) {
            drawList.addRectFilled(onPlay ? x : x + playWidth, y, onPlay ? x + playWidth : x + width, y + height,
                    packed(HOVER));
        }

        // The play icon in whole pixels: four columns, 8, 6, 4 and 2 pixels tall
        float px = x + 4.0F * unit;
        float py = y + 3.0F * unit;
        int playColor = packed(0xFF000000 | text);

        for (int i = 0; i < 4; i++) {
            drawList.addRectFilled(px + i * unit, py + i * unit, px + (i + 1) * unit, py + (8 - i) * unit, playColor);
        }

        ImGuiText.of(Component.literal(label(id)))
                .withColor(text)
                .scrolling(Math.max(10.0F * unit, width - playWidth - 4.0F * unit))
                .draw(drawList, x + playWidth + 2.0F * unit, y + 3.0F * unit);

        if (onPlay) ImGuiWidgets.tooltip(Component.translatable("assembler_core.sound_picker.play"));

        if (clicked) {
            if (onPlay) {
                preview(id, 1.0F, 1.0F);
            } else {
                pick(() -> onPick.accept(id));
            }
        }

        ImGui.popID();
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
