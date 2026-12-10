package com.macuguita.mod_assembler.client.impl.theme;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.Nullable;

/**
 * What the pushed themes change about the textured widgets. Everything is looked up by the sprite the widget would use
 * without a theme.
 *
 * @param sprites the replacement of each replaced sprite
 * @param inks the colors that go with a sprite
 * @param panelColors the widget colors on a panel, by {@code ImGuiCol} index
 * @param styleColors the {@code ImGuiCol} indices a theme has set itself
 */
@ApiStatus.Internal
public record ThemeLook(Map<ResourceLocation, ResourceLocation> sprites, Map<ResourceLocation, Inks> inks,
        Map<ResourceLocation, Map<Integer, Integer>> panelColors, Set<Integer> styleColors) {
    private static final Deque<ThemeLook> PUSHED = new ArrayDeque<>();

    /**
     * Two colors as {@code 0xRRGGBB}: of text and disabled text on a button, of text and popups on a panel, of text and
     * hint in a text field.
     */
    public record Inks(int first, int second) {}

    public static ThemeLook current() {
        ThemeLook look = PUSHED.peek();

        return look != null ? look : BuiltinThemes.DEFAULT_LOOK;
    }

    public static ResourceLocation sprite(ResourceLocation original) {
        return current().sprites.getOrDefault(original, original);
    }

    @Nullable
    public static Inks inks(ResourceLocation original) {
        return current().inks.get(original);
    }

    // The colors that go with a sprite of the library under no theme in particular
    public static Inks defaultInks(ResourceLocation original) {
        return Objects.requireNonNull(BuiltinThemes.DEFAULT_LOOK.inks.get(original), original::toString);
    }

    public static void resetFrame() {
        PUSHED.clear();
    }

    static void push(ThemeLook look) {
        PUSHED.push(look);
    }

    static void pop() {
        PUSHED.poll();
    }

    // This look with another on top of it
    ThemeLook with(ThemeLook over) {
        Map<ResourceLocation, ResourceLocation> newSprites = new HashMap<>(sprites);
        newSprites.putAll(over.sprites);
        Map<ResourceLocation, Inks> newInks = new HashMap<>(inks);
        newInks.putAll(over.inks);
        // A new background, or a color set for all widgets, replaces what the panels had before
        Map<ResourceLocation, Map<Integer, Integer>> newPanels = new HashMap<>();
        panelColors.forEach((panel, colors) -> {
            if (over.sprites.containsKey(panel)) return;

            Map<Integer, Integer> kept = new HashMap<>(colors);
            kept.keySet().removeAll(over.styleColors);
            newPanels.put(panel, kept);
        });
        over.panelColors.forEach(
                (panel, colors) -> newPanels.computeIfAbsent(panel, key -> new HashMap<>()).putAll(colors));
        Set<Integer> newColors = new HashSet<>(styleColors);
        newColors.addAll(over.styleColors);

        return new ThemeLook(newSprites, newInks, newPanels, newColors);
    }
}
