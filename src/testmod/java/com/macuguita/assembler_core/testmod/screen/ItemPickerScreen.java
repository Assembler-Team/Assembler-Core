package com.macuguita.assembler_core.testmod.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

import com.macuguita.assembler_core.client.api.ImGuiScreen;
import com.macuguita.assembler_core.client.api.render.ImGuiComponents;
import com.macuguita.assembler_core.client.api.render.ImGuiItems;
import com.macuguita.assembler_core.testmod.DemoItems;
import com.macuguita.assembler_core.testmod.Screens;
import com.macuguita.imgui.ImGui;
import com.macuguita.imgui.ImGuiListClipper;
import com.macuguita.imgui.flag.ImGuiCol;
import com.macuguita.imgui.flag.ImGuiCond;
import com.macuguita.imgui.flag.ImGuiStyleVar;
import com.macuguita.imgui.flag.ImGuiWindowFlags;
import com.macuguita.imgui.type.ImString;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

// Picks an item like the creative inventory, plus a tab with the player's inventory. Needs a loaded world.
public final class ItemPickerScreen extends ImGuiScreen {
    private static final int COLUMNS = 13;
    private static final int MAX_ROWS = 9;
    private static final int MIN_ROWS = 3;
    // Height of everything in the window apart from the grid, with some margin
    private static final float SURROUNDINGS = 170.0F;
    private static final float ITEM = 32.0F;
    private static final float PADDING = 2.0F;
    private static final float GAP = 2.0F;
    private static final float SLOT = ITEM + PADDING * 2.0F;
    private static final int FLAGS = ImGuiWindowFlags.AlwaysAutoResize | ImGuiWindowFlags.NoCollapse
            | ImGuiWindowFlags.NoSavedSettings;

    private final Screen parent;
    private final Consumer<ItemStack> onPick;
    private final List<Tab> tabs = new ArrayList<>();
    private final List<ItemStack> shown = new ArrayList<>();
    private final ImString search = new ImString(64);
    private final ImGuiListClipper clipper = new ImGuiListClipper();
    private boolean clipperDestroyed;
    private @Nullable ItemStack picked;
    private Tab selected;

    public ItemPickerScreen(Screen parent, Consumer<ItemStack> onPick) {
        super(Component.translatable("screen.assembler_core_testmod.item_picker"));
        this.parent = parent;
        this.onPick = onPick;
        buildTabs(Minecraft.getInstance());
        select(tabs.get(0));
    }

    private void buildTabs(Minecraft mc) {
        List<ItemStack> everything = new ArrayList<>();

        if (mc.level != null) {
            CreativeModeTabs.tryRebuildTabContents(mc.level.enabledFeatures(), true, mc.level.registryAccess());
            everything.addAll(CreativeModeTabs.searchTab().getDisplayItems());
        }

        tabs.add(new Tab(Component.literal("All items"), DemoItems.stack(Items.COMPASS), everything, everything));

        if (mc.level != null) {
            for (CreativeModeTab tab : CreativeModeTabs.tabs()) {
                if (tab.getType() == CreativeModeTab.Type.CATEGORY && tab.shouldDisplay()) {
                    tabs.add(new Tab(tab.getDisplayName(), tab.getIconItem(), new ArrayList<>(tab.getDisplayItems()),
                            everything));
                }
            }
        }

        List<ItemStack> carried = new ArrayList<>();

        if (mc.player != null) {
            Inventory inventory = mc.player.getInventory();

            for (int i = 0; i < inventory.getContainerSize(); i++) {
                ItemStack stack = inventory.getItem(i);

                if (!stack.isEmpty()) carried.add(stack.copy());
            }
        }

        // Searching the inventory only looks through the inventory
        tabs.add(new Tab(Component.literal("Inventory"), DemoItems.stack(Items.CHEST), carried, carried));
    }

    @Override
    public void renderImGui() {
        if (clipperDestroyed) return;

        ImGui.setNextWindowPos(ImGui.getIO().getDisplaySizeX() / 2.0F, ImGui.getIO().getDisplaySizeY() / 2.0F,
                ImGuiCond.Always, 0.5F, 0.5F);

        if (ImGui.begin("Pick an item", FLAGS)) {
            float width = COLUMNS * (SLOT + GAP) + ImGui.getStyle().getScrollbarSize();

            pushSlotStyle();
            tabButtons();
            ImGui.popStyleVar(2);

            if (ImGui.isWindowAppearing()) ImGui.setKeyboardFocusHere();

            ImGui.setNextItemWidth(width);

            if (ImGui.inputTextWithHint("##search", "Search...", search)) refresh();

            pushSlotStyle();

            if (ImGui.beginChild("grid", width, rows() * (SLOT + GAP))) {
                grid();
            }

            ImGui.endChild();
            ImGui.popStyleVar(2);

            ImGuiComponents.text(selected.name);
            ImGui.sameLine();
            ImGui.textDisabled(shown.size() + " items");

            if (ImGui.button("Cancel")) onClose();
        }

        ImGui.end();

        // Closing the screen frees the clipper right away, so it has to wait until the grid is done with it
        if (picked != null) {
            onPick.accept(picked);
            onClose();
        }
    }

    private static void pushSlotStyle() {
        ImGui.pushStyleVar(ImGuiStyleVar.FramePadding, PADDING, PADDING);
        ImGui.pushStyleVar(ImGuiStyleVar.ItemSpacing, GAP, GAP);
    }

    private void tabButtons() {
        for (int i = 0; i < tabs.size(); i++) {
            Tab tab = tabs.get(i);

            if (i % COLUMNS != 0) ImGui.sameLine();

            boolean active = tab == selected;

            if (active) ImGui.pushStyleColor(ImGuiCol.Button, ImGui.getColorU32(ImGuiCol.CheckMark));

            ImGui.pushID(i);
            boolean clicked = ImGuiItems.button("tab", tab.icon, ITEM);
            ImGui.popID();

            if (active) ImGui.popStyleColor();
            if (ImGui.isItemHovered()) ImGui.setTooltip(tab.name.getString());

            if (clicked) {
                search.set("");
                select(tab);
            }
        }
    }

    // As many rows as fit into the game window
    private static int rows() {
        int fitting = (int) ((ImGui.getIO().getDisplaySizeY() - SURROUNDINGS) / (SLOT + GAP));

        return Math.max(MIN_ROWS, Math.min(MAX_ROWS, fitting));
    }

    private void grid() {
        if (shown.isEmpty()) {
            ImGui.text("Nothing matches");
            return;
        }

        clipper.begin((shown.size() + COLUMNS - 1) / COLUMNS, SLOT + GAP);

        while (clipper.step()) {
            for (int row = clipper.getDisplayStart(); row < clipper.getDisplayEnd(); row++) {
                int end = Math.min(shown.size(), (row + 1) * COLUMNS);

                for (int index = row * COLUMNS; index < end; index++) {
                    if (index > row * COLUMNS) ImGui.sameLine();

                    slot(index);
                }
            }
        }

        clipper.end();
    }

    private void slot(int index) {
        ItemStack stack = shown.get(index);
        ImGui.pushID(index);
        boolean clicked = ImGuiItems.button("slot", stack, ITEM);
        ImGui.popID();

        if (ImGui.isItemHovered()) ImGuiItems.tooltip(stack);

        if (clicked) {
            picked = stack.copy();
        }
    }

    private void select(Tab tab) {
        selected = tab;
        refresh();
    }

    private void refresh() {
        String query = search.get().trim().toLowerCase(Locale.ROOT);
        shown.clear();

        if (query.isEmpty()) {
            shown.addAll(selected.items);
            return;
        }

        for (ItemStack stack : selected.searched) {
            if (stack.getHoverName().getString().toLowerCase(Locale.ROOT).contains(query)
                    || BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().contains(query)) {
                shown.add(stack);
            }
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

    private record Tab(Component name, ItemStack icon, List<ItemStack> items, List<ItemStack> searched) {}
}
