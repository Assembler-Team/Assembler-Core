package com.macuguita.assembler_core.client.api.picker;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

import com.macuguita.assembler_core.client.api.anim.SmoothScroll;
import com.macuguita.assembler_core.client.api.render.ImGuiParticles;
import com.macuguita.assembler_core.client.api.render.ImGuiText;
import com.macuguita.assembler_core.client.api.render.ImGuiTexture;
import com.macuguita.assembler_core.client.api.widget.ImGuiWidgets;
import com.macuguita.imgui.ImDrawList;
import com.macuguita.imgui.ImGui;
import com.macuguita.imgui.ImGuiListClipper;
import com.macuguita.imgui.callback.ImListClipperCallback;
import com.macuguita.imgui.flag.ImGuiCol;
import com.macuguita.imgui.flag.ImGuiWindowFlags;
import com.macuguita.imgui.type.ImString;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * Picks a particle that needs no options (flame, heart, smoke...), from a grid of their textures that can be searched.
 */
public final class ParticlePickerScreen extends ImGuiPickerScreen {
    private static final float CELL = 22.0F;
    private static final int COLUMNS = 12;
    private static final int CELL_BACKGROUND = 0xFF373737;
    private static final int HOVER = 0x60FFFFFF;

    private final Consumer<ResourceLocation> onPick;
    private final List<ResourceLocation> all = new ArrayList<>();
    private final ImString search = new ImString(50);
    private final SmoothScroll scroll = SmoothScroll.create();
    private List<ResourceLocation> shown = List.of();

    /**
     * Creates a particle picker.
     *
     * @param parent the screen to go back to
     * @param onPick what to do with the particle type picked, once back on the parent
     */
    public ParticlePickerScreen(Screen parent, Consumer<ResourceLocation> onPick) {
        super(Component.translatable("assembler_core.particle_picker.title"), parent);
        this.onPick = Objects.requireNonNull(onPick, "onPick");
    }

    /**
     * Draws the first texture of a particle type, or a question mark when it has none.
     *
     * @param drawList where to draw
     * @param particle the particle type
     * @param x the left edge
     * @param y the top edge
     * @param size the width and height
     */
    public static void drawParticle(ImDrawList drawList, ResourceLocation particle, float x, float y, float size) {
        Optional<ImGuiTexture> texture = ImGuiParticles.texture(particle);

        if (texture.isPresent()) {
            texture.get().draw(drawList, x, y, size, size);
            return;
        }

        ImGuiText unknown = ImGuiText.of(Component.literal("?")).withColor(textColor());
        unknown.draw(drawList, x + (size - unknown.width()) / 2.0F, y + (size - unknown.height()) / 2.0F);
    }

    @Override
    protected void init() {
        if (all.isEmpty()) {
            for (ParticleType<?> type : BuiltInRegistries.PARTICLE_TYPE) {
                if (type instanceof SimpleParticleType) {
                    ResourceLocation key = BuiltInRegistries.PARTICLE_TYPE.getKey(type);

                    if (key != null) all.add(key);
                }
            }

            all.sort(Comparator.comparing(ResourceLocation::toString));
        }

        refresh();
    }

    private void refresh() {
        String query = search.get().toLowerCase(Locale.ROOT).trim();
        List<ResourceLocation> result = new ArrayList<>();

        for (ResourceLocation id : all) {
            if (query.isEmpty() || id.toString().contains(query)) result.add(id);
        }

        shown = result;
    }

    private static String label(ResourceLocation id) {
        return id.getNamespace().equals("minecraft") ? id.getPath() : id.toString();
    }

    @Override
    protected String windowId() {
        return "##particle_picker";
    }

    @Override
    protected float contentWidth() {
        return COLUMNS * CELL + 8.0F;
    }

    @Override
    protected Component titleNote() {
        return Component.literal(Integer.toString(shown.size()));
    }

    @Override
    protected void renderPanel(float unit) {
        float cell = CELL * unit;
        int visibleRows = clamp((int) ((ImGui.getIO().getDisplaySizeY() / unit - 96.0F) / CELL), 3, 8);

        if (searchField("particle_search", search)) {
            refresh();
            scroll.reset();
        }

        gap(unit, 2.0F);
        ImGui.pushStyleColor(ImGuiCol.ChildBg, 0);

        if (ImGuiWidgets.beginChild("##particle_grid", contentWidth() * unit, visibleRows * cell,
                ImGuiWindowFlags.NoScrollWithMouse)) {
            scroll.apply();

            if (shown.isEmpty()) {
                ImGuiText.of(Component.translatable("assembler_core.particle_picker.nothing"))
                        .withColor(textColor())
                        .submit();
            } else {
                int rows = (shown.size() + COLUMNS - 1) / COLUMNS;
                ImDrawList drawList = ImGui.getWindowDrawList();
                ImGuiListClipper.forEach(rows, Math.round(cell), new ImListClipperCallback() {
                    @Override
                    public void accept(int row) {
                        row(drawList, row, cell, unit);
                    }
                });
            }
        }

        ImGuiWidgets.endChild();
        ImGui.popStyleColor();
    }

    private void row(ImDrawList drawList, int row, float cell, float unit) {
        float rowY = ImGui.getCursorScreenPosY();
        float rowX = ImGui.getCursorScreenPosX();
        ImGui.dummy(COLUMNS * cell, cell);

        for (int column = 0; column < COLUMNS; column++) {
            int index = row * COLUMNS + column;

            if (index >= shown.size()) break;

            float x = rowX + column * cell;
            ImGui.setCursorScreenPos(x, rowY);
            ImGui.pushID(index);
            boolean clicked = ImGui.invisibleButton("##particle", cell, cell);
            boolean hovered = ImGui.isItemHovered();
            drawList.addRectFilled(x + unit, rowY + unit, x + cell - unit, rowY + cell - unit,
                    packed(CELL_BACKGROUND));
            ResourceLocation id = shown.get(index);
            drawParticle(drawList, id, x + 3.0F * unit, rowY + 3.0F * unit, cell - 6.0F * unit);

            if (hovered) {
                drawList.addRectFilled(x + unit, rowY + unit, x + cell - unit, rowY + cell - unit, packed(HOVER));
                ImGuiWidgets.tooltip(Component.literal(label(id)));
            }

            if (clicked) pick(() -> onPick.accept(id));

            ImGui.popID();
        }

        ImGui.setCursorScreenPos(rowX, rowY + cell);
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
