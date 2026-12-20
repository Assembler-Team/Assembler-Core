package com.macuguita.assembler_core.client.api;

import java.util.Locale;
import java.util.Objects;

import com.macuguita.assembler_core.client.api.render.ImGuiText;
import com.macuguita.assembler_core.client.impl.Tints;
import com.macuguita.assembler_core.impl.AssemblerCoreConstants;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Contract;
//? if >=26.1 {
/*import net.minecraft.network.chat.FontDescription;
*///?}

/**
 * Pictures of keys and mouse buttons for use in text, such as "Press [E] to talk".
 *
 * <p>The pictures are components, so they work wherever Minecraft draws text: its screens, tooltips and chat, and
 * {@link ImGuiText}. Dear ImGui's own widgets cannot show them. A key is an empty keycap with its name written on it in
 * small letters, so there is one for every key.
 *
 * <p>Usage:
 * <pre>
 * Component.translatable("yourmod.hint", KeyIcons.of(Minecraft.getInstance().options.keyUse))
 * Component.empty().append(KeyIcons.control()).append(KeyIcons.of("S"))
 * </pre>
 *
 * <p>The pictures are those of the font {@code assembler_core:keys}, which resource packs can replace. Ask for them when
 * they are shown instead of keeping them: key bindings change, and so can the widths of a resource pack's letters. A
 * line of text with them is 12 GUI units tall where they are, two above and one below ordinary text.
 */
public final class KeyIcons {
    private static final ResourceLocation FONT =
            ResourceLocation.fromNamespaceAndPath(AssemblerCoreConstants.MOD_ID, "keys");
    // Surrounding text must not make the pieces wider or slant them, which would pull them apart
    private static final Style STYLE = style();

    // The characters of the font that are not letters
    private static final char CAP_LEFT = '\uE000';
    private static final char CAP_MIDDLE = '\uE001';
    private static final char CAP_RIGHT = '\uE002';
    private static final char COMMAND = '\uE010';
    private static final char OPTION = '\uE011';
    private static final char MOUSE_LEFT = '\uE012';
    private static final char MOUSE_RIGHT = '\uE013';
    private static final char MOUSE_MIDDLE = '\uE014';
    private static final char MOUSE_DRAG = '\uE015';
    private static final char SCROLL = '\uE016';
    // Moves back by 1, and the characters after it by 2, 4 and so on
    private static final char BACK = '\uE100';
    // The same forward
    private static final char FORWARD = '\uE110';

    // How far the label is from the left edge of its cap
    private static final int PADDING = 4;
    private static final int NARROWEST_LABEL = 5;
    // Combined width of the left and right cap end pieces
    private static final int CAP_ENDS_WIDTH = 6;

    private static final boolean MAC = System.getProperty("os.name", "").startsWith("Mac");

    private KeyIcons() {}

    private static Style style() {
        //? if >=26.1 {
        /*Style font = Style.EMPTY.withFont(new FontDescription.Resource(FONT));
        *///?} else {
        Style font = Style.EMPTY.withFont(FONT);
        //?}

        return font.withColor(Tints.WHITE)
                .withBold(false)
                .withItalic(false)
                .withUnderlined(false)
                .withStrikethrough(false)
                .withObfuscated(false);
    }

    /**
     * A keycap with a text of your choice on it. Render thread only.
     *
     * @param label the name of the key, such as {@code E} or {@code Esc}; shown in capitals
     * @return the picture
     */
    @Contract(value = "_ -> new", pure = true)
    public static MutableComponent of(String label) {
        Objects.requireNonNull(label, "label");

        String text = label.toUpperCase(Locale.ROOT);
        // The font puts a space of one unit after every letter, which is not wanted after the last
        int textWidth = Minecraft.getInstance().font.width(Component.literal(text).withStyle(STYLE)) - 1;
        int labelWidth = Math.max(NARROWEST_LABEL, textWidth);
        int capWidth = labelWidth + 2 * PADDING;
        StringBuilder result = new StringBuilder();

        // Each piece is followed by the space of one unit, which is taken back
        result.append(CAP_LEFT).append(BACK);

        for (int i = CAP_ENDS_WIDTH; i < capWidth; i++) {
            result.append(CAP_MIDDLE).append(BACK);
        }

        result.append(CAP_RIGHT).append(BACK);

        // Back over the cap to write on it, a narrow label in its middle
        int indent = PADDING + (labelWidth - textWidth) / 2;
        back(result, capWidth - indent);
        result.append(text);
        // The cursor is behind the last letter's space; move it to a space behind the cap
        forward(result, capWidth - indent - textWidth);

        return picture(result.toString());
    }

    /**
     * The picture of the key or mouse button bound to a key binding. Render thread only.
     *
     * @param mapping the key binding
     * @return the picture
     */
    @Contract(value = "_ -> new", pure = true)
    public static MutableComponent of(KeyMapping mapping) {
        Objects.requireNonNull(mapping, "mapping");

        return of(InputConstants.getKey(mapping.saveString()));
    }

    /**
     * The picture of a key or mouse button. Render thread only.
     *
     * @param key the key
     * @return the picture
     */
    @Contract(value = "_ -> new", pure = true)
    public static MutableComponent of(InputConstants.Key key) {
        Objects.requireNonNull(key, "key");

        // Names are the same in every version, unlike the numbers of keys
        return switch (key.getName()) {
            case "key.mouse.left" -> mouseLeft();
            case "key.mouse.right" -> mouseRight();
            case "key.mouse.middle" -> mouseMiddle();
            case "key.keyboard.left.control", "key.keyboard.right.control" -> of("Ctrl");
            case "key.keyboard.left.shift", "key.keyboard.right.shift" -> of("Shift");
            case "key.keyboard.left.alt", "key.keyboard.right.alt" -> MAC ? option() : of("Alt");
            case "key.keyboard.left.win", "key.keyboard.right.win" -> MAC ? command() : of("Win");
            case "key.keyboard.escape" -> of("Esc");
            case "key.keyboard.space" -> of("Space");
            case "key.keyboard.tab" -> of("Tab");
            case "key.keyboard.enter" -> of("Enter");
            case "key.keyboard.backspace" -> of("Bksp");
            case "key.keyboard.delete" -> of("Del");
            case "key.keyboard.insert" -> of("Ins");
            case "key.keyboard.page.up" -> of("PgUp");
            case "key.keyboard.page.down" -> of("PgDn");
            case "key.keyboard.caps.lock" -> of("Caps");
            case "key.keyboard.left" -> of("←");
            case "key.keyboard.up" -> of("↑");
            case "key.keyboard.right" -> of("→");
            case "key.keyboard.down" -> of("↓");
            case "key.keyboard.unknown" -> of("?");
            default -> of(shortName(key));
        };
    }

    // What the keyboard's layout writes on the key, in Minecraft's words where it has no character
    private static String shortName(InputConstants.Key key) {
        String name = key.getName();

        if (name.startsWith("key.mouse.")) return "M" + name.substring("key.mouse.".length());
        if (name.startsWith("key.keyboard.keypad.")) {
            String pad = name.substring("key.keyboard.keypad.".length());

            if (pad.length() == 1) return "KP" + pad;
        }

        return key.getDisplayName().getString();
    }

    /**
     * {@return the key of shortcuts such as copying: Command on macOS and Ctrl elsewhere} Render thread only.
     */
    @Contract(value = "-> new", pure = true)
    public static MutableComponent control() {
        return MAC ? command() : of("Ctrl");
    }

    /**
     * {@return the Alt key, which is Option on macOS} Render thread only.
     */
    @Contract(value = "-> new", pure = true)
    public static MutableComponent alt() {
        return MAC ? option() : of("Alt");
    }

    /**
     * {@return the Command key of Apple keyboards}
     */
    @Contract(value = "-> new", pure = true)
    public static MutableComponent command() {
        return picture(String.valueOf(COMMAND));
    }

    /**
     * {@return the Option key of Apple keyboards}
     */
    @Contract(value = "-> new", pure = true)
    public static MutableComponent option() {
        return picture(String.valueOf(OPTION));
    }

    /**
     * {@return a mouse with its left button marked}
     */
    @Contract(value = "-> new", pure = true)
    public static MutableComponent mouseLeft() {
        return picture(String.valueOf(MOUSE_LEFT));
    }

    /**
     * {@return a mouse with its right button marked}
     */
    @Contract(value = "-> new", pure = true)
    public static MutableComponent mouseRight() {
        return picture(String.valueOf(MOUSE_RIGHT));
    }

    /**
     * {@return a mouse with its wheel marked, for a click of it}
     */
    @Contract(value = "-> new", pure = true)
    public static MutableComponent mouseMiddle() {
        return picture(String.valueOf(MOUSE_MIDDLE));
    }

    /**
     * {@return a mouse being dragged}
     */
    @Contract(value = "-> new", pure = true)
    public static MutableComponent mouseDrag() {
        return picture(String.valueOf(MOUSE_DRAG));
    }

    /**
     * {@return a mouse whose wheel is turned}
     */
    @Contract(value = "-> new", pure = true)
    public static MutableComponent scroll() {
        return picture(String.valueOf(SCROLL));
    }

    private static void back(StringBuilder text, int distance) {
        move(text, BACK, distance);
    }

    private static void forward(StringBuilder text, int distance) {
        move(text, FORWARD, distance);
    }

    // The distance as a sum of powers of two, which the font has a character for each
    private static void move(StringBuilder text, char one, int distance) {
        for (int bit = 7; bit >= 0; bit--) {
            while (distance >= 1 << bit) {
                text.append((char) (one + bit));
                distance -= 1 << bit;
            }
        }
    }

    // Children, so that what the caller appends does not take the keys' font
    private static MutableComponent picture(String characters) {
        return Component.empty().append(Component.literal(characters).withStyle(STYLE));
    }
}
