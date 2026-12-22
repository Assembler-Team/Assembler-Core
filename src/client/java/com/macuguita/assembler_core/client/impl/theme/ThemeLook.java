package com.macuguita.assembler_core.client.impl.theme;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import com.macuguita.assembler_core.client.api.theme.ImGuiTheme;
import com.macuguita.assembler_core.client.impl.widget.Skin;
import com.macuguita.imgui.ImGui;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import org.jetbrains.annotations.ApiStatus;

/**
 * What the pushed themes change about the textured widgets. Everything is looked up by the sprite the widget would use
 * without a theme.
 *
 * @param sprites the replacement of each replaced sprite
 * @param inks the colors that go with a sprite
 * @param panelColors the widget colors on a panel, by {@code ImGuiCol} index
 * @param styleColors the {@code ImGuiCol} indices a theme has set itself
 * @param sounds the sound of clicking, by the idle sprite of a button style or {@link #ANY_WIDGET}; empty for silence
 */
@ApiStatus.Internal
public record ThemeLook(Map<ResourceLocation, ResourceLocation> sprites, Map<ResourceLocation, Inks> inks,
        Map<ResourceLocation, Map<Integer, Integer>> panelColors, Set<Integer> styleColors,
        Map<ResourceLocation, Optional<SoundEvent>> sounds) {
    /** What the sound of widgets without one of their own is kept under. */
    public static final ResourceLocation ANY_WIDGET = Skin.sprite("any_widget");

    private static final Deque<ThemeLook> PUSHED = new ArrayDeque<>();

    // The window padding of each pushed theme, kept for popups opened where a window has changed it
    private static final Deque<Padding> PADDINGS = new ArrayDeque<>();

    /** A window padding in ImGui coordinates. */
    public record Padding(float x, float y) {}

    /**
     * Two colors as {@code 0xRRGGBB}: of text and disabled text on a button, of text and popups on a panel, of text and
     * hint in a text field, of text and hovered entries in a dropdown.
     */
    public record Inks(int first, int second) {}

    public static ThemeLook current() {
        ThemeLook look = PUSHED.peek();

        return look != null ? look : BuiltinThemes.DEFAULT_LOOK;
    }

    public static ResourceLocation sprite(ResourceLocation original) {
        return current().sprites.getOrDefault(original, original);
    }

    public static Optional<Inks> inks(ResourceLocation original) {
        return Optional.ofNullable(current().inks.get(original));
    }

    // The look that pushing theme always ends up with, or empty while BuiltinThemes is initializing or for custom types
    @SuppressWarnings("OptionalOfNullableMisuse")
    static Optional<ThemeLook> fixedLook(ImGuiTheme theme) {
        if (theme instanceof RootTheme || theme instanceof DearImGuiTheme) {
            // DEFAULT_LOOK is briefly null while BuiltinThemes is initializing it
            return Optional.ofNullable(BuiltinThemes.DEFAULT_LOOK);
        }

        if (theme instanceof CustomTheme custom) {
            return Optional.ofNullable(custom.resolvedLook());
        }

        if (theme instanceof FontTheme font) {
            return fixedLook(font.theme());
        }

        return Optional.empty();
    }

    // The colors that go with a sprite of the library under no theme in particular
    public static Inks defaultInks(ResourceLocation original) {
        return Objects.requireNonNull(BuiltinThemes.DEFAULT_LOOK.inks.get(original), original::toString);
    }

    // The sound of clicking a button of this style, or another widget for ANY_WIDGET
    public static Optional<SoundEvent> clickSound(ResourceLocation style) {
        Map<ResourceLocation, Optional<SoundEvent>> sounds = current().sounds;
        Optional<SoundEvent> own = sounds.get(style);

        return own != null ? own : sounds.getOrDefault(ANY_WIDGET, Optional.empty());
    }

    // The window padding the innermost theme was pushed with. Empty outside of any theme.
    public static Optional<Padding> windowPadding() {
        return Optional.ofNullable(PADDINGS.peek());
    }

    public static void resetFrame() {
        PUSHED.clear();
        PADDINGS.clear();
    }

    static void push(ThemeLook look) {
        PUSHED.push(look);
        PADDINGS.push(new Padding(ImGui.getStyle().getWindowPaddingX(), ImGui.getStyle().getWindowPaddingY()));
    }

    static void pop() {
        PUSHED.poll();
        PADDINGS.poll();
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

        // A sound set for all widgets replaces those the styles had before
        Map<ResourceLocation, Optional<SoundEvent>> newSounds = new HashMap<>();

        if (!over.sounds.containsKey(ANY_WIDGET)) newSounds.putAll(sounds);

        newSounds.putAll(over.sounds);

        return new ThemeLook(newSprites, newInks, newPanels, newColors, newSounds);
    }
}
