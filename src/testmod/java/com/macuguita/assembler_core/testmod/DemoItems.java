package com.macuguita.assembler_core.testmod;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
//? if >=26.1 {
/*import net.minecraft.core.registries.BuiltInRegistries;
*///?}

public final class DemoItems {
    private DemoItems() {}

    public static boolean areComponentsBound() {
        return areComponentsBound(Items.DIAMOND_SWORD);
    }

    public static boolean areComponentsBound(Item item) {
        //? if >=26.1 {
        /*return BuiltInRegistries.ITEM.wrapAsHolder(item).areComponentsBound();
        *///?} else {
        return true;
        //?}
    }

    public static ItemStack stack(Item item) {
        return stack(item, 1);
    }

    public static ItemStack stack(Item item, int count) {
        return areComponentsBound(item) ? new ItemStack(item, count) : ItemStack.EMPTY;
    }
}
