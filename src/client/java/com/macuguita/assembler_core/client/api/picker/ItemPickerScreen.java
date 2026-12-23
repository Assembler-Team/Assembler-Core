package com.macuguita.assembler_core.client.api.picker;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

import com.macuguita.assembler_core.client.api.anim.SmoothScroll;
import com.macuguita.assembler_core.client.api.render.ImGuiItems;
import com.macuguita.assembler_core.client.api.render.ImGuiSprite;
import com.macuguita.assembler_core.client.api.render.ImGuiText;
import com.macuguita.assembler_core.client.api.widget.ImGuiWidgets;
import com.macuguita.assembler_core.client.impl.theme.ThemeLook;
import com.macuguita.assembler_core.client.impl.widget.Skin;
import com.macuguita.imgui.ImDrawList;
import com.macuguita.imgui.ImGui;
import com.macuguita.imgui.ImGuiListClipper;
import com.macuguita.imgui.callback.ImListClipperCallback;
import com.macuguita.imgui.flag.ImGuiCol;
import com.macuguita.imgui.flag.ImGuiStyleVar;
import com.macuguita.imgui.flag.ImGuiWindowFlags;
import com.macuguita.imgui.type.ImString;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.Nullable;

/**
 * Picks an item like the creative inventory: a tab for each creative category, a search over all items, and a tab
 * with the player's inventory. {@link #blocks(Screen, Consumer)} makes it a block picker, which keeps only the items
 * of blocks and adds a tab of the blocks that have no item (water, fire, portals...). Needs a loaded world.
 */
public final class ItemPickerScreen extends ImGuiPickerScreen {
    private static final float SLOT = 18.0F;
    private static final int COLUMNS = 13;
    private static final float TAB_GAP = 2.0F;
    private static final int HOVER = 0x60FFFFFF;
    private static final int SELECTED_TAB = 0xFFFFFFFF;

    private static int lastItemTab;
    private static int lastBlockTab;

    /**
     * What was picked.
     *
     * @param stack a copy of the stack picked
     * @param block the block it stands for, in a block picker; null in an item picker
     * @param fromInventory whether it was picked from the player's inventory, with its count and data
     */
    public record Pick(ItemStack stack, @Nullable Block block, boolean fromInventory) {}

    private record Tab(Component name, ItemStack icon, Supplier<List<ItemStack>> items, boolean inventory) {}

    private final Consumer<Pick> onPick;
    private final boolean blocks;
    private final Predicate<ItemStack> filter;
    private final Map<ItemStack, Block> itemless = new IdentityHashMap<>();
    private final List<Tab> tabs = new ArrayList<>();
    private final ImString search = new ImString(50);
    private final SmoothScroll scroll = SmoothScroll.create();
    private int tab;
    private List<ItemStack> shown = List.of();

    private ItemPickerScreen(Screen parent, boolean blocks, Consumer<Pick> onPick) {
        super(Component.translatable(blocks ? "assembler_core.block_picker.title" : "assembler_core.item_picker.title"),
                parent);
        this.onPick = Objects.requireNonNull(onPick, "onPick");
        this.blocks = blocks;
        this.filter = blocks ? stack -> stack.getItem() instanceof BlockItem || itemless.containsKey(stack)
                : stack -> true;
    }

    /**
     * Creates an item picker.
     *
     * @param parent the screen to go back to
     * @param onPick what to do with the item picked, once back on the parent
     * @return the picker
     */
    public static ItemPickerScreen items(Screen parent, Consumer<Pick> onPick) {
        return new ItemPickerScreen(parent, false, onPick);
    }

    /**
     * Creates a block picker.
     *
     * @param parent the screen to go back to
     * @param onPick what to do with the block picked, once back on the parent; its {@link Pick#block()} is not null
     * @return the picker
     */
    public static ItemPickerScreen blocks(Screen parent, Consumer<Pick> onPick) {
        return new ItemPickerScreen(parent, true, onPick);
    }

    @Override
    protected void init() {
        if (tabs.isEmpty()) {
            buildTabs();
            tab = clamp(blocks ? lastBlockTab : lastItemTab, 0, Math.max(0, tabs.size() - 1));
        }

        refresh();
    }

    private void buildTabs() {
        if (minecraft == null || minecraft.level == null) return;

        var level = minecraft.level;
        CreativeModeTabs.tryRebuildTabContents(level.enabledFeatures(), true, level.registryAccess());
        CreativeModeTab search = CreativeModeTabs.searchTab();
        List<ItemStack> others = blocks ? BlockIcons.itemlessBlocks(itemless) : List.of();
        tabs.add(new Tab(Component.translatable("assembler_core.picker.all"), new ItemStack(Items.COMPASS), () -> {
            List<ItemStack> items = new ArrayList<>(search.getDisplayItems());
            items.addAll(others);
            return items;
        }, false));

        for (CreativeModeTab creative : CreativeModeTabs.tabs()) {
            if (creative.getType() != CreativeModeTab.Type.CATEGORY || !creative.shouldDisplay()) continue;

            List<ItemStack> items = new ArrayList<>(creative.getDisplayItems());
            items.removeIf(filter.negate());

            if (!items.isEmpty()) tabs.add(new Tab(creative.getDisplayName(), creative.getIconItem(), () -> items, false));
        }

        if (blocks) {
            tabs.add(new Tab(Component.translatable("assembler_core.block_picker.other_blocks"),
                    new ItemStack(Items.BARRIER), () -> others, false));
        }

        tabs.add(new Tab(Component.translatable("assembler_core.picker.inventory"), new ItemStack(Items.CHEST),
                this::inventory, true));
    }

    private List<ItemStack> inventory() {
        List<ItemStack> items = new ArrayList<>();

        if (minecraft != null && minecraft.player != null) {
            Inventory inventory = minecraft.player.getInventory();

            for (int i = 0; i < inventory.getContainerSize(); i++) {
                ItemStack stack = inventory.getItem(i);

                if (!stack.isEmpty()) items.add(stack.copy());
            }
        }

        return items;
    }

    private void refresh() {
        if (tabs.isEmpty()) {
            shown = List.of();
            return;
        }

        String query = search.get().trim().toLowerCase(Locale.ROOT);
        Tab current = tabs.get(tab);
        // A search looks through every item, unless it is in the inventory
        List<ItemStack> source = query.isEmpty() || current.inventory() ? current.items().get()
                : tabs.get(0).items().get();
        List<ItemStack> result = new ArrayList<>();

        for (ItemStack stack : source) {
            if (!filter.test(stack)) continue;

            if (query.isEmpty() || stack.getHoverName().getString().toLowerCase(Locale.ROOT).contains(query)
                    || BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().contains(query)) {
                result.add(stack);
            }
        }

        shown = result;
    }

    @Override
    protected String windowId() {
        return "##item_picker";
    }

    @Override
    protected float contentWidth() {
        return COLUMNS * SLOT + 8.0F;
    }

    @Override
    protected @Nullable Component titleNote() {
        return tabs.isEmpty() ? null : tabs.get(tab).name();
    }

    @Override
    protected void renderPanel(float unit) {
        if (tabs.isEmpty()) {
            ImGuiText.of(Component.translatable("assembler_core.picker.no_world")).withColor(textColor()).submit();
            return;
        }

        float slot = SLOT * unit;
        int tabsPerRow = Math.max(1, (int) ((COLUMNS * SLOT + TAB_GAP) / (SLOT + TAB_GAP)));
        int tabRows = (tabs.size() + tabsPerRow - 1) / tabsPerRow;
        int visibleRows = clamp(
                (int) ((ImGui.getIO().getDisplaySizeY() / unit - 105.0F - tabRows * (SLOT + TAB_GAP)) / SLOT), 3, 9);
        ImGuiSprite slotSprite = ImGuiSprite.of(ThemeLook.sprite(Skin.sprite("item_slot")));

        // The category tabs, in rows TAB_GAP apart
        ImGui.pushStyleVar(ImGuiStyleVar.ItemSpacing, TAB_GAP * unit, TAB_GAP * unit);
        ImDrawList drawList = ImGui.getWindowDrawList();

        for (int i = 0; i < tabs.size(); i++) {
            if (i % tabsPerRow != 0) ImGui.sameLine(0.0F, TAB_GAP * unit);

            tabButton(drawList, slotSprite, i, slot, unit);
        }

        ImGui.popStyleVar();
        gap(unit, 2.0F - TAB_GAP);

        if (searchField("item_search", search)) {
            refresh();
            scroll.reset();
        }

        gap(unit, 2.0F);
        ImGui.pushStyleColor(ImGuiCol.ChildBg, 0);

        if (ImGuiWidgets.beginChild("##item_grid", contentWidth() * unit, visibleRows * slot,
                ImGuiWindowFlags.NoScrollWithMouse)) {
            scroll.apply();

            if (shown.isEmpty()) {
                ImGuiText.of(Component.translatable("assembler_core.picker.nothing")).withColor(textColor()).submit();
            } else {
                int rows = (shown.size() + COLUMNS - 1) / COLUMNS;
                ImDrawList gridDrawList = ImGui.getWindowDrawList();
                ImGuiListClipper.forEach(rows, Math.round(slot), new ImListClipperCallback() {
                    @Override
                    public void accept(int row) {
                        row(gridDrawList, slotSprite, row, slot, unit);
                    }
                });
            }
        }

        ImGuiWidgets.endChild();
        ImGui.popStyleColor();
    }

    private void tabButton(ImDrawList drawList, ImGuiSprite slotSprite, int index, float slot, float unit) {
        float x = ImGui.getCursorScreenPosX();
        float y = ImGui.getCursorScreenPosY();
        ImGui.pushID(index);
        boolean clicked = ImGui.invisibleButton("##tab", slot, slot);
        slotSprite.draw(drawList, x, y, slot, slot);
        ImGuiItems.draw(drawList, tabs.get(index).icon(), x + unit, y + unit, 16.0F * unit);

        if (index == tab) {
            // One GUI pixel around the slot, in filled strips: a stroked rectangle is centered on its edge and lands
            // half a pixel off
            int color = packed(SELECTED_TAB);
            drawList.addRectFilled(x - unit, y - unit, x + slot + unit, y, color);
            drawList.addRectFilled(x - unit, y + slot, x + slot + unit, y + slot + unit, color);
            drawList.addRectFilled(x - unit, y, x, y + slot, color);
            drawList.addRectFilled(x + slot, y, x + slot + unit, y + slot, color);
        }

        if (ImGui.isItemHovered()) ImGuiWidgets.tooltip(tabs.get(index).name());

        if (clicked) {
            tab = index;

            if (blocks) {
                lastBlockTab = index;
            } else {
                lastItemTab = index;
            }

            search.set("");
            refresh();
            scroll.reset();
        }

        ImGui.popID();
    }

    private void row(ImDrawList drawList, ImGuiSprite slotSprite, int row, float slot, float unit) {
        float rowY = ImGui.getCursorScreenPosY();
        float rowX = ImGui.getCursorScreenPosX();
        ImGui.dummy(COLUMNS * slot, slot);

        for (int column = 0; column < COLUMNS; column++) {
            int index = row * COLUMNS + column;
            float x = rowX + column * slot;

            if (index >= shown.size()) {
                slotSprite.draw(drawList, x, rowY, slot, slot);
                continue;
            }

            ItemStack stack = shown.get(index);
            ImGui.setCursorScreenPos(x, rowY);
            ImGui.pushID(index);
            boolean clicked = ImGui.invisibleButton("##item", slot, slot);
            slotSprite.draw(drawList, x, rowY, slot, slot);
            ImGuiItems.draw(drawList, stack, x + unit, rowY + unit, 16.0F * unit);

            if (ImGui.isItemHovered()) {
                drawList.addRectFilled(x + unit, rowY + unit, x + slot - unit, rowY + slot - unit, packed(HOVER));
                ImGuiItems.tooltip(stack);
            }

            if (clicked) {
                Pick picked = new Pick(stack.copy(), blocks ? blockOf(stack) : null, tabs.get(tab).inventory());
                pick(() -> onPick.accept(picked));
            }

            ImGui.popID();
        }

        ImGui.setCursorScreenPos(rowX, rowY + slot);
    }

    private @Nullable Block blockOf(ItemStack stack) {
        Block itemlessBlock = itemless.get(stack);

        if (itemlessBlock != null) return itemlessBlock;

        return stack.getItem() instanceof BlockItem blockItem ? blockItem.getBlock() : null;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
