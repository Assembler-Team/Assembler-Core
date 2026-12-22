package com.macuguita.assembler_core.testmod.screen;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;

import com.macuguita.assembler_core.client.api.ImGuiScreen;
import com.macuguita.assembler_core.client.api.render.ImGuiParticles;
import com.macuguita.assembler_core.client.api.render.ImGuiTexture;
import com.macuguita.assembler_core.testmod.Screens;
import com.macuguita.imgui.ImDrawList;
import com.macuguita.imgui.ImGui;
import com.macuguita.imgui.ImGuiListClipper;
import com.macuguita.imgui.flag.ImGuiCol;
import com.macuguita.imgui.flag.ImGuiCond;
import com.macuguita.imgui.flag.ImGuiStyleVar;
import com.macuguita.imgui.flag.ImGuiWindowFlags;
import com.macuguita.imgui.type.ImString;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jspecify.annotations.Nullable;

// Picks a particle from animated previews with search. Only particles without extra options are listed.
public final class ParticlePickerScreen extends ImGuiScreen {
    private static final int COLUMNS = 12;
    private static final int MAX_ROWS = 8;
    private static final int MIN_ROWS = 3;
    // Height of everything in the window apart from the grid, with some margin
    private static final float SURROUNDINGS = 130.0F;
    private static final float CELL = 40.0F;
    private static final float SPRITE = 32.0F;
    private static final float GAP = 2.0F;
    private static final int FLAGS = ImGuiWindowFlags.AlwaysAutoResize | ImGuiWindowFlags.NoCollapse
            | ImGuiWindowFlags.NoSavedSettings;

    private final Screen parent;
    private final Consumer<ResourceLocation> onPick;
    private final List<ResourceLocation> all = new ArrayList<>();
    private final List<ResourceLocation> shown = new ArrayList<>();
    private final ImString search = new ImString(64);
    private final ImGuiListClipper clipper = new ImGuiListClipper();
    private boolean clipperDestroyed;
    private @Nullable ResourceLocation picked;

    public ParticlePickerScreen(Screen parent, Consumer<ResourceLocation> onPick) {
        super(Component.translatable("screen.assembler_core_testmod.particle_picker"));
        this.parent = parent;
        this.onPick = onPick;

        for (ParticleType<?> type : BuiltInRegistries.PARTICLE_TYPE) {
            if (type instanceof SimpleParticleType) {
                ResourceLocation key = BuiltInRegistries.PARTICLE_TYPE.getKey(type);

                if (key != null) all.add(key);
            }
        }

        all.sort(Comparator.comparing(Object::toString));
        shown.addAll(all);
    }

    @Override
    public void renderImGui() {
        if (clipperDestroyed) return;

        ImGui.setNextWindowPos(ImGui.getIO().getDisplaySizeX() / 2.0F, ImGui.getIO().getDisplaySizeY() / 2.0F,
                ImGuiCond.Always, 0.5F, 0.5F);

        if (ImGui.begin("Pick a particle", FLAGS)) {
            float width = COLUMNS * (CELL + GAP) + ImGui.getStyle().getScrollbarSize();

            if (ImGui.isWindowAppearing()) ImGui.setKeyboardFocusHere();

            ImGui.setNextItemWidth(width);

            if (ImGui.inputTextWithHint("##search", "Search...", search)) refresh();

            if (ImGui.beginChild("grid", width, rows() * (CELL + GAP))) {
                grid();
            }

            ImGui.endChild();

            ImGui.text(shown.size() + " particles");

            if (ImGui.button("Cancel")) onClose();
        }

        ImGui.end();

        // Closing the screen frees the clipper right away, so it has to wait until the grid is done with it
        if (picked != null) {
            onPick.accept(picked);
            onClose();
        }
    }

    // As many rows as fit into the game window
    private static int rows() {
        int fitting = (int) ((ImGui.getIO().getDisplaySizeY() - SURROUNDINGS) / (CELL + GAP));

        return Math.max(MIN_ROWS, Math.min(MAX_ROWS, fitting));
    }

    private void grid() {
        if (shown.isEmpty()) {
            ImGui.text("Nothing matches");
            return;
        }

        ImGui.pushStyleVar(ImGuiStyleVar.ItemSpacing, GAP, GAP);
        clipper.begin((shown.size() + COLUMNS - 1) / COLUMNS, CELL + GAP);

        while (clipper.step()) {
            for (int row = clipper.getDisplayStart(); row < clipper.getDisplayEnd(); row++) {
                int end = Math.min(shown.size(), (row + 1) * COLUMNS);

                for (int index = row * COLUMNS; index < end; index++) {
                    if (index > row * COLUMNS) ImGui.sameLine();

                    cell(shown.get(index));
                }
            }
        }

        clipper.end();
        ImGui.popStyleVar();
    }

    private void cell(ResourceLocation particle) {
        float x = ImGui.getCursorScreenPosX();
        float y = ImGui.getCursorScreenPosY();
        ImGui.pushID(particle.toString());
        boolean clicked = ImGui.invisibleButton("particle", CELL, CELL);
        boolean hovered = ImGui.isItemHovered();
        ImGui.popID();

        ImDrawList drawList = ImGui.getWindowDrawList();
        drawList.addRectFilled(x, y, x + CELL, y + CELL,
                ImGui.getColorU32(hovered ? ImGuiCol.ButtonHovered : ImGuiCol.FrameBg));
        float inset = (CELL - SPRITE) / 2.0F;
        Optional<ImGuiTexture> preview = ImGuiParticles.texture(particle);

        if (preview.isPresent()) {
            preview.get().draw(drawList, x + inset, y + inset, SPRITE, SPRITE);
        } else {
            drawList.addText(x + CELL / 2.0F - 4.0F, y + CELL / 2.0F - 7.0F, ImGui.getColorU32(ImGuiCol.Text), "?");
        }

        if (hovered) ImGui.setTooltip(particle.toString());

        if (clicked) {
            picked = particle;
        }
    }

    private void refresh() {
        String query = search.get().trim().toLowerCase(Locale.ROOT);
        shown.clear();

        for (ResourceLocation particle : all) {
            if (particle.toString().contains(query)) shown.add(particle);
        }
    }

    @Override
    public void removed() {
        if (!clipperDestroyed) {
            clipper.destroy();
            clipperDestroyed = true;
        }

        super.removed();
    }

    @Override
    public void onClose() {
        Screens.open(parent);
    }
}
