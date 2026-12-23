package com.macuguita.assembler_core.client.impl.widget;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Pattern;

import com.macuguita.assembler_core.client.api.anim.Easing;
import com.macuguita.assembler_core.client.api.render.ImGuiItems;
import com.macuguita.assembler_core.client.api.render.ImGuiSprite;
import com.macuguita.assembler_core.client.api.render.ImGuiText;
import com.macuguita.assembler_core.client.api.widget.ImGuiButton;
import com.macuguita.assembler_core.client.api.widget.ImGuiButtonStyle;
import com.macuguita.assembler_core.client.api.widget.ImGuiTextBox;
import com.macuguita.assembler_core.client.impl.Checks;
import com.macuguita.assembler_core.client.impl.GuiScales;
import com.macuguita.assembler_core.client.impl.ImGuiBackend;
import com.macuguita.assembler_core.client.impl.Tints;
import com.macuguita.assembler_core.client.impl.theme.ThemeLook;
import com.macuguita.imgui.ImDrawList;
import com.macuguita.imgui.flag.ImGuiCol;
import com.macuguita.imgui.flag.ImGuiCond;
import com.macuguita.imgui.flag.ImGuiKey;
import com.macuguita.imgui.flag.ImGuiMouseButton;
import com.macuguita.imgui.flag.ImGuiStyleVar;
import com.macuguita.imgui.flag.ImGuiWindowFlags;
import com.macuguita.imgui.internal.ImGui;
import com.macuguita.imgui.type.ImBoolean;
import com.macuguita.imgui.type.ImFloat;
import com.macuguita.imgui.type.ImInt;
import com.macuguita.imgui.type.ImString;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.Nullable;
//? if >=26.1 {
/*import net.minecraft.network.chat.FontDescription;
*///?}

/**
 * The widgets of the Assembler look. Lengths named in pixels are Minecraft GUI units.
 */
@ApiStatus.Internal
public final class TexturedWidgets {
    private static final float TITLE_SCALE = 1.5F;
    private static final float ICON_BUTTON_SIZE = 16.0F;
    private static final float TOGGLE_HEIGHT = 14.0F;
    private static final float SWITCH_WIDTH = 22.0F;
    private static final float SWITCH_HEIGHT = 12.0F;
    // The knob of a switch, between its 1 pixel edges, and how long it takes to slide across
    private static final float KNOB_WIDTH = 10.0F;
    private static final float SWITCH_SECONDS = 0.2F;
    // How fast the knob goes over the slide, drawn by To0pa: slow to start, then faster and faster until a sudden stop
    // near the end. Pairs of time and speed, from 0 to 1; where the knob is comes from adding up its speed
    private static final float[] SWITCH_SPEED = {
            0.00F, 0.00F, 0.03F, 0.00F, 0.10F, 0.02F, 0.25F, 0.02F, 0.30F, 0.05F, 0.40F, 0.15F, 0.50F, 0.20F,
            0.60F, 0.25F, 0.66F, 0.38F, 0.70F, 0.50F, 0.75F, 0.73F, 0.80F, 0.89F, 0.85F, 0.98F, 0.88F, 1.00F,
            0.91F, 0.91F, 0.94F, 0.50F, 0.98F, 0.08F, 1.00F, 0.00F};
    private static final Easing SWITCH_EASING = speedCurve(SWITCH_SPEED, 256);
    private static final float GLYPH_HEIGHT = 8.0F;
    private static final float SLOT_SIZE = 18.0F;
    private static final float FIELD_HEIGHT = 16.0F;
    private static final float FIELD_INSET = 4.0F;
    private static final float SECTION_GAP = 4.0F;
    private static final float SECTION_ARROW_SIZE = 7.0F;
    // Between the fold arrow and the heading
    private static final float SECTION_ARROW_GAP = 3.0F;
    private static final float SEPARATOR_OPACITY = 0.25F;
    private static final float DISABLED_OPACITY = 0.5F;
    private static final int SLOT_HIGHLIGHT = 0x60FFFFFF;
    private static final float ARROW_SIZE = 5.0F;
    private static final float ARROW_INSET = 10.0F;
    private static final float OPTION_HEIGHT = 13.0F;
    private static final float OPTION_GAP = 2.0F;
    private static final float LIST_PADDING = 3.0F;
    private static final float LIST_ROWS = 8.0F;
    private static final float BULLET_INSET = 4.0F;
    private static final float BULLET_SIZE = 2.0F;
    private static final float OPTION_TEXT_INSET = 11.0F;
    // How long a dropdown list takes to unroll when it opens, and to roll back up when it closes, moving
    // gently at both ends, a screen pixel at a time
    private static final float LIST_OPEN_SECONDS = 0.15F;
    private static final float LIST_CLOSE_SECONDS = 0.12F;
    private static final Easing LIST_EASING = Easing.SINE_IN_OUT;
    // A frame slower than this moves the list only as far as one this long would, so that it does not skip ahead
    private static final float LIST_MAX_STEP = 1.0F / 30.0F;
    // The frame of a list is not squeezed shorter than its top and bottom edges: below that, it is cut
    private static final float LIST_FRAME_MIN_HEIGHT = 5.0F;
    // A slider's track, its handle (which sticks out a pixel above and below), and the gap before its name
    private static final float SLIDER_HEIGHT = 12.0F;
    private static final float HANDLE_WIDTH = 7.0F;
    private static final float HANDLE_HEIGHT = 14.0F;
    private static final float SLIDER_LABEL_GAP = 4.0F;
    private static final float SLIDER_NUMBER_MIN_WIDTH = 24.0F;
    // A slider of decimals ticks this many times along its length; none ticks more often than this
    private static final int FLOAT_SLIDER_TICKS = 20;
    private static final long TICK_GAP_NANOS = 30_000_000L;

    private static final ResourceLocation TOGGLE_ON = Skin.sprite("toggle_on");
    private static final ResourceLocation TOGGLE_OFF = Skin.sprite("toggle_off");
    private static final ResourceLocation ITEM_SLOT = Skin.sprite("item_slot");
    private static final ResourceLocation SECTION_EXPANDED = Skin.sprite("section_expanded");
    private static final ResourceLocation SECTION_COLLAPSED = Skin.sprite("section_collapsed");
    private static final ResourceLocation DROPDOWN = Skin.sprite("dropdown_choice");
    private static final ResourceLocation DROPDOWN_LIST = Skin.sprite("dropdown_selector");
    private static final ResourceLocation DROPDOWN_CLOSED = Skin.sprite("dropdown1");
    private static final ResourceLocation DROPDOWN_OPEN = Skin.sprite("dropdown2");
    private static final ResourceLocation SLIDER = Skin.sprite("slider");
    private static final ResourceLocation TEXT_FIELD = Skin.sprite("text_field");
    private static final ResourceLocation SLIDER_HANDLE = Skin.sprite("slider_handle");
    private static final ResourceLocation SLIDER_HANDLE_HIGHLIGHTED = Skin.sprite("slider_handle_highlighted");
    private static final ResourceLocation SLIDER_HANDLE_DISABLED = Skin.sprite("slider_handle_disabled");
    private static final Style TITLE_STYLE = titleStyle();

    private static final int BOX_LIFETIME = 600;
    private static final Map<Integer, Box> BOXES = new HashMap<>();
    private static int lastPrune;
    private static boolean lastEnter;
    private static boolean lastFocused;

    // The width of the list being submitted and how many options it has had so far. Only one can be open at a time
    private static float optionWidth;
    private static int listOptions;
    // How tall each list was the last time it was submitted, to place it below or above its field before it begins
    private static final Map<Integer, Float> LIST_HEIGHTS = new HashMap<>();
    // The list that is open, how long it has been, and how much of it is unrolled
    private static int openList;
    private static float openElapsed;
    private static float listShown = 1.0F;
    // What the open list showed this frame, and a list that closed and is still rolling up
    private static @Nullable ListPicture recording;
    private static @Nullable ListPicture closing;
    // The dropdown whose list a press on its field has just closed, so that letting go does not open it again
    private static int reopenBlocked;
    // The slider whose value is being typed, in the one box they share, and what was typed when it was confirmed
    private static final Pattern NON_NUMERIC = Pattern.compile("[^0-9.\\-]");
    private static final ImGuiTextBox SLIDER_BOX = singleLineBox();
    private static int editingSlider;
    private static boolean sliderBoxFresh;
    private static double typedValue = Double.NaN;
    // The step each slider was at, to tick when it changes
    private static final Map<Integer, Integer> SLIDER_STEPS = new HashMap<>();
    private static long lastTick;

    private TexturedWidgets() {}

    // The easing whose speed over time follows the given pairs of time and speed, straight between them
    private static Easing speedCurve(float[] points, int samples) {
        float[] position = new float[samples + 1];
        float total = 0.0F;

        for (int i = 1; i <= samples; i++) {
            float time = (i - 0.5F) / samples;
            total += speedAt(points, time) / samples;
            position[i] = total;
        }

        for (int i = 0; i <= samples; i++) {
            position[i] /= total;
        }

        return progress -> {
            float scaled = Math.min(1.0F, Math.max(0.0F, progress)) * samples;
            int below = Math.min(samples - 1, (int) scaled);
            float within = scaled - below;

            return position[below] + (position[below + 1] - position[below]) * within;
        };
    }

    private static float speedAt(float[] points, float time) {
        for (int i = 2; i < points.length; i += 2) {
            if (time <= points[i]) {
                float span = points[i] - points[i - 2];
                float along = span > 0.0F ? (time - points[i - 2]) / span : 1.0F;

                return points[i - 1] + (points[i + 1] - points[i - 1]) * along;
            }
        }

        return points[points.length - 1];
    }

    private static ImGuiTextBox singleLineBox() {
        ImGuiTextBox box = new ImGuiTextBox();
        box.setSingleLine(true);
        box.setCharacterLimit(32);
        box.setPlaceholder(Component.empty());

        return box;
    }

    private static Style titleStyle() {
        //? if >=26.1 {
        /*return Style.EMPTY.withFont(new FontDescription.Resource(Skin.sprite("title")));
        *///?} else {
        return Style.EMPTY.withFont(Skin.sprite("title"));
        //?}
    }

    public static void label(Component text) {
        ImGuiBackend.requireFrame();

        ImGuiText.of(text).withColor(Skin.textColor()).submit();
    }

    public static void title(Component text) {
        ImGuiBackend.requireFrame();

        // A text keeps a font of its own, as the title font is only given to what surrounds it
        ImGuiText.of(Component.empty().withStyle(TITLE_STYLE).append(text))
                .withColor(Skin.textColor())
                .withScale(TITLE_SCALE)
                .submit();
    }

    public static void title(Component text, float maxWidth) {
        Checks.requirePositive(maxWidth, "Maximum width");
        ImGuiBackend.requireFrame();

        ImGuiText.of(Component.empty().withStyle(TITLE_STYLE).append(text))
                .withColor(Skin.textColor())
                .withScale(TITLE_SCALE)
                .scrolling(maxWidth)
                .submit();
    }

    public static void section(Component text) {
        ImGuiBackend.requireFrame();

        float pixel = GuiScales.guiPixel();
        ImGuiText heading = sectionHeading(text);
        float x = ImGui.getCursorScreenPosX();
        float y = ImGui.getCursorScreenPosY();
        float textWidth = heading.width();
        float height = heading.height();
        float width = Math.max(textWidth, ImGui.getContentRegionAvailX());
        ImGui.dummy(width, height);

        if (!ImGui.isItemVisible()) return;

        ImDrawList drawList = ImGui.getWindowDrawList();
        heading.draw(drawList, x, y);
        drawSectionRule(drawList, x + textWidth + SECTION_GAP * pixel, x + width, y, pixel,
                ImGui.getColorU32(ImGuiCol.Text));
    }

    public static boolean section(Component text, ImBoolean open) {
        ImGuiBackend.requireFrame();

        float pixel = GuiScales.guiPixel();
        // The fold arrow of NPC Assembler's categories: a pixel art chevron, "v" when open and ">" when folded
        float arrowSize = SECTION_ARROW_SIZE * pixel;
        float arrowIndent = (SECTION_ARROW_SIZE + SECTION_ARROW_GAP) * pixel;
        ImGuiText heading = sectionHeading(text);
        float x = ImGui.getCursorScreenPosX();
        float y = ImGui.getCursorScreenPosY();
        float textWidth = heading.width();
        float height = heading.height();
        float width = Math.max(arrowIndent + textWidth, ImGui.getContentRegionAvailX());
        String label = text.getString();
        boolean clicked = ImGui.invisibleButton(label.isEmpty() ? "##section" : "##section_" + label, width, height);
        boolean off = Skin.isLastItemDisabled();

        if (clicked) {
            open.set(!open.get());
            ClickSounds.play(ThemeLook.ANY_WIDGET);
        }

        if (!ImGui.isItemVisible()) return open.get();

        ImDrawList drawList = ImGui.getWindowDrawList();
        float alpha = off ? DISABLED_OPACITY : 1.0F;
        int color = ImGui.getColorU32(ImGuiCol.Text, alpha);

        // White in the texture, so that it takes the color of the heading
        themed(open.get() ? SECTION_EXPANDED : SECTION_COLLAPSED)
                .withColor(Skin.textColor())
                .withAlpha(alpha)
                .draw(drawList, x, y, arrowSize, arrowSize);

        heading.withAlpha(alpha).draw(drawList, x + arrowIndent, y);
        drawSectionRule(drawList, x + arrowIndent + textWidth + SECTION_GAP * pixel, x + width, y, pixel, color);

        return open.get();
    }

    private static ImGuiText sectionHeading(Component text) {
        return ImGuiText.of(Component.empty().withStyle(ChatFormatting.BOLD).append(text))
                .withColor(Skin.textColor());
    }

    private static void drawSectionRule(ImDrawList drawList, float lineLeft, float lineRight, float y, float pixel,
            int color) {
        float lineTop = y + (float) Math.floor(GLYPH_HEIGHT / 2.0F) * pixel;

        if (lineLeft < lineRight) {
            drawList.addRectFilled(lineLeft, lineTop, lineRight, lineTop + pixel, color);
        }
    }

    public static void separator() {
        ImGuiBackend.requireFrame();

        float pixel = GuiScales.guiPixel();
        float x = ImGui.getCursorScreenPosX();
        float y = ImGui.getCursorScreenPosY();
        float width = Math.max(pixel, ImGui.getContentRegionAvailX());
        ImGui.dummy(width, pixel);

        if (ImGui.isItemVisible()) {
            ImGui.getWindowDrawList()
                    .addRectFilled(x, y, x + width, y + pixel, ImGui.getColorU32(ImGuiCol.Text, SEPARATOR_OPACITY));
        }
    }

    public static boolean iconButton(ResourceLocation sprite, ImGuiButtonStyle style, Component name) {
        ImGuiBackend.requireFrame();

        float size = ICON_BUTTON_SIZE * GuiScales.guiPixel();
        float x = ImGui.getCursorScreenPosX();
        float y = ImGui.getCursorScreenPosY();
        boolean clicked = ImGui.invisibleButton("##" + sprite + name.getString(), size, size);
        boolean off = Skin.isLastItemDisabled();
        boolean hovered = ImGui.isItemHovered();

        if (clicked) ClickSounds.play(style.normalSprite());

        if (ImGui.isItemVisible()) {
            ResourceLocation background;

            if (off) {
                background = style.disabledSprite();
            } else if (hovered) {
                background = style.highlightedSprite();
            } else {
                background = style.normalSprite();
            }

            // Styles of one's own color the picture like the library's icon buttons
            ThemeLook.Inks inks = ThemeLook.inks(style.normalSprite())
                    .orElseGet(() -> ThemeLook.defaultInks(ImGuiButtonStyle.ICON.normalSprite()));

            ImDrawList drawList = ImGui.getWindowDrawList();
            themed(background).draw(drawList, x, y, size, size);
            themed(sprite).withColor(off ? inks.second() : inks.first()).draw(drawList, x, y, size, size);
        }

        if (hovered) tooltip(List.of(name));

        return clicked;
    }

    public static void tooltip(List<? extends FormattedText> lines) {
        ImGuiBackend.requireFrame();

        if (lines.isEmpty()) return;

        Tooltips.begin();

        try {
            int color = Skin.textColor();

            for (FormattedText line : lines) {
                ImGuiText.of(line).withShadow().withColor(color).submit();
            }
        } finally {
            Tooltips.end();
        }
    }

    public static boolean toggle(Component name, ImBoolean value) {
        ImGuiBackend.requireFrame();

        float pixel = GuiScales.guiPixel();
        float x = ImGui.getCursorScreenPosX();
        float y = ImGui.getCursorScreenPosY();
        float height = TOGGLE_HEIGHT * pixel;
        ImGuiText text = ImGuiText.of(name).withColor(Skin.textColor());
        // Never narrower than its contents, as in a window that sizes itself to them
        float needed = text.width() + (SWITCH_WIDTH + 2.0F * GLYPH_HEIGHT) * pixel;
        float width = Math.max(needed, ImGui.getContentRegionAvailX());
        String label = name.getString();
        String buttonId = label.isEmpty() ? "##toggle" : "##" + label;
        int id = ImGui.getID(buttonId);
        boolean clicked = ImGui.invisibleButton(buttonId, width, height);
        boolean off = Skin.isLastItemDisabled();

        if (clicked) {
            value.set(!value.get());
            ClickSounds.playSwitch(value.get());
        }

        if (ImGui.isItemVisible()) {
            ImDrawList drawList = ImGui.getWindowDrawList();
            float alpha = off ? DISABLED_OPACITY : 1.0F;
            text.withAlpha(alpha).draw(drawList, x, y + (height - GLYPH_HEIGHT * pixel) / 2.0F);
            drawSwitch(drawList, id, value.get(), x + width - SWITCH_WIDTH * pixel,
                    y + (height - SWITCH_HEIGHT * pixel) / 2.0F, alpha);
        }

        return clicked;
    }

    /**
     * Draws the switch of a toggle, 22 by 12 GUI pixels. When it is turned on or off, its knob slides across and takes
     * the other color over a moment, instead of jumping; the switch of an identifier drawn for the first time does not
     * move. The knob is the half of the switch between its edges, as in the library's own switches.
     */
    public static void playSwitchSound(boolean on) {
        ImGuiBackend.requireFrame();

        ClickSounds.playSwitch(on);
    }

    public static void drawSwitch(ImDrawList drawList, int id, boolean on, float x, float y, float alpha) {
        ImGuiBackend.requireFrame();

        float pixel = GuiScales.guiPixel();
        float width = SWITCH_WIDTH * pixel;
        float height = SWITCH_HEIGHT * pixel;
        float shown = WidgetMotion.toward(id, on ? 1.0F : 0.0F, SWITCH_SECONDS, SWITCH_EASING);
        ImGuiSprite onSprite = themed(TOGGLE_ON).withAlpha(alpha);
        ImGuiSprite offSprite = themed(TOGGLE_OFF).withAlpha(alpha);
        float travel = SWITCH_WIDTH - 2.0F - KNOB_WIDTH;
        // Whole pixels, so the knob never smears across two
        float shift = Math.round(shown * travel) * pixel;

        if (shown <= 0.001F) {
            offSprite.draw(drawList, x, y, width, height);
            return;
        }

        if (shown >= 0.999F) {
            onSprite.draw(drawList, x, y, width, height);
            return;
        }

        float knobLeft = x + pixel + shift;
        float knobRight = knobLeft + KNOB_WIDTH * pixel;
        float top = y - pixel;
        float bottom = y + height + pixel;

        // Behind the knob, the track of the switch turned on; ahead of it, that of the switch turned off
        drawList.pushClipRect(x, top, knobLeft, bottom, true);
        onSprite.draw(drawList, x, y, width, height);
        drawList.popClipRect();
        drawList.pushClipRect(knobRight, top, x + width, bottom, true);
        offSprite.draw(drawList, x, y, width, height);
        drawList.popClipRect();

        // The knob of each, moved under the other, blended from one color to the other
        drawList.pushClipRect(knobLeft, top, knobRight, bottom, true);
        offSprite.draw(drawList, x + shift, y, width, height);
        themed(TOGGLE_ON).withAlpha(alpha * shown).draw(drawList, x + shift - travel * pixel, y, width, height);
        drawList.popClipRect();
    }

    // A slider has the identifier given, or one made from its name, which is shown at its right when there is one
    public static boolean slider(String id, @Nullable Component name, ImFloat value, float min, float max,
            String format) {
        ImGuiBackend.requireFrame();

        float range = max - min;
        float current = Math.min(max, Math.max(min, value.get()));
        float fraction = range > 0.0F ? (current - min) / range : 0.0F;
        String shown = String.format(Locale.ROOT, format, current);
        String widest = widerText(String.format(Locale.ROOT, format, min), String.format(Locale.ROOT, format, max));
        float picked = sliderTrack(id, name, fraction, shown, widest);
        float next = current;

        if (!Double.isNaN(typedValue)) {
            next = (float) Math.min(max, Math.max(min, typedValue));
        } else if (picked != fraction) {
            next = min + picked * range;
        }

        boolean changed = next != value.get();
        value.set(next);
        float nextShare = range > 0.0F ? (next - min) / range : 0.0F;
        int step = (int) Math.floor(nextShare * FLOAT_SLIDER_TICKS + 1.0E-4F);

        if (changed) {
            tickStep(id, step, nextShare);
        } else {
            recordStep(id, step);
        }

        return changed;
    }

    public static boolean slider(String id, @Nullable Component name, ImInt value, int min, int max) {
        ImGuiBackend.requireFrame();

        int range = max - min;
        int current = Math.min(max, Math.max(min, value.get()));
        float fraction = range > 0 ? (float) (current - min) / range : 0.0F;
        String widest = widerText(Integer.toString(min), Integer.toString(max));
        float picked = sliderTrack(id, name, fraction, Integer.toString(current), widest);
        int next = current;

        if (!Double.isNaN(typedValue)) {
            next = (int) Math.min(max, Math.max(min, Math.round(typedValue)));
        } else if (picked != fraction) {
            next = min + Math.round(picked * range);
        }

        boolean changed = next != value.get();
        value.set(next);

        if (changed) {
            tickStep(id, next, range > 0 ? (float) (next - min) / range : 0.0F);
        } else {
            recordStep(id, next);
        }

        return changed;
    }

    private static void recordStep(String id, int step) {
        SLIDER_STEPS.put(ImGui.getID("##" + id), step);
    }

    // A tick each time a slider moved by the user reaches another step, its pitch rising along the slider
    private static void tickStep(String id, int step, float share) {
        Integer before = SLIDER_STEPS.put(ImGui.getID("##" + id), step);

        if (before == null || before == step) return;

        long now = System.nanoTime();

        if (now - lastTick < TICK_GAP_NANOS) return;

        lastTick = now;
        ClickSounds.playTick(share);
    }

    private static String widerText(String first, String second) {
        return ImGuiText.of(Component.literal(first)).width() >= ImGuiText.of(Component.literal(second)).width()
                ? first : second;
    }

    // A pixel art slider: its value in a box, then an inset track with a tick every 5 pixels and a handle dragged
    // along it, then its name if it has one. Clicking the value lets one type another. Gives the share of the track
    // the handle was dragged to, or the one given when it was not, and leaves a typed value in typedValue
    private static float sliderTrack(String id, @Nullable Component name, float fraction, String shownValue,
            String widestValue) {
        typedValue = Double.NaN;
        float pixel = GuiScales.guiPixel();
        // Whole GUI pixels, as half pixels blur the sprites
        float x = Math.round(ImGui.getCursorScreenPosX() / pixel) * pixel;
        float y = Math.round(ImGui.getCursorScreenPosY() / pixel) * pixel;
        float height = FIELD_HEIGHT * pixel;
        float handleWidth = HANDLE_WIDTH * pixel;
        float handleHeight = HANDLE_HEIGHT * pixel;
        float gap = SLIDER_LABEL_GAP * pixel;
        // The value box fits the widest value of the slider, so it does not change size while dragging
        float numberWidth = Math.max(SLIDER_NUMBER_MIN_WIDTH * pixel, (float) Math.ceil(
                ImGuiText.of(Component.literal(widestValue)).width() / pixel + 2.0F * FIELD_INSET) * pixel);
        float itemWidth = (float) Math.floor(ImGui.calcItemWidth() / pixel) * pixel;
        float width = Math.max(3.0F * handleWidth, itemWidth - numberWidth - gap);
        int key = ImGui.getID("##" + id);
        float alpha;

        // The value, or the box it is typed in
        ImGui.setCursorScreenPos(x, y);
        boolean typing = editingSlider == key;

        if (typing) {
            if (!SLIDER_BOX.isFocused() && !sliderBoxFresh) {
                // Clicked away: the typed value counts
                commitTyped();
            } else {
                sliderBoxFresh = false;
                SLIDER_BOX.submit("##" + id + "_typed", numberWidth, height);
                String text = SLIDER_BOX.text();
                String digits = NON_NUMERIC.matcher(text).replaceAll("");

                if (!digits.equals(text)) SLIDER_BOX.setText(digits);

                if (SLIDER_BOX.consumeEnter()) {
                    commitTyped();
                    ImGuiTextBox.clearFocus();
                } else if (ImGui.isKeyPressed(ImGuiKey.Escape, false)) {
                    editingSlider = 0;
                    ImGuiTextBox.clearFocus();
                }
            }
        }

        if (editingSlider != key) {
            boolean clickedNumber = ImGui.invisibleButton("##" + id + "_number", numberWidth, height);
            boolean numberOff = Skin.isLastItemDisabled();
            alpha = numberOff ? DISABLED_OPACITY : 1.0F;

            if (ImGui.isItemVisible()) {
                ImDrawList drawList = ImGui.getWindowDrawList();
                themed(TEXT_FIELD).withAlpha(alpha).draw(drawList, x, y, numberWidth, height);
                ImGuiText number = ImGuiText.of(Component.literal(shownValue)).withColor(fieldInk()).withAlpha(alpha);
                float numberX = x + Math.round((numberWidth - number.width()) / 2.0F / pixel) * pixel;
                drawFitted(drawList, number, Math.max(x + pixel, numberX), y + 4.0F * pixel,
                        numberWidth - 2.0F * pixel);
            }

            if (clickedNumber && !numberOff) {
                ClickSounds.play(ThemeLook.ANY_WIDGET);
                editingSlider = key;
                sliderBoxFresh = true;
                SLIDER_BOX.setText(shownValue);
                SLIDER_BOX.focus();
                SLIDER_BOX.select(0, shownValue.length());
            }
        }

        // The track and its handle
        float trackX = x + numberWidth + gap;
        ImGui.setCursorScreenPos(trackX, y);
        ImGui.invisibleButton("##" + id, width, height);
        boolean off = Skin.isLastItemDisabled();
        boolean hovered = ImGui.isItemHovered();
        boolean active = ImGui.isItemActive();
        float travel = width - handleWidth;
        float picked = fraction;
        alpha = off ? DISABLED_OPACITY : 1.0F;

        if (active && !off) {
            float dragged = (ImGui.getMousePosX() - trackX - handleWidth / 2.0F) / travel;
            picked = Math.min(1.0F, Math.max(0.0F, dragged));
        }

        if (ImGui.isItemVisible()) {
            ImDrawList drawList = ImGui.getWindowDrawList();
            float handleY = y + (height - handleHeight) / 2.0F;
            themed(SLIDER).withAlpha(alpha).draw(drawList, trackX, handleY + pixel, width, SLIDER_HEIGHT * pixel);
            float handleX = trackX + Math.round(picked * travel / pixel) * pixel;
            ResourceLocation handle;

            if (off) {
                handle = SLIDER_HANDLE_DISABLED;
            } else if (hovered || active) {
                handle = SLIDER_HANDLE_HIGHLIGHTED;
            } else {
                handle = SLIDER_HANDLE;
            }

            themed(handle).draw(drawList, handleX, handleY, handleWidth, handleHeight);
        }

        if (name == null || name.getString().isEmpty()) return picked;

        // The name, at the right of the track like Dear ImGui's own sliders
        ImGuiText label = ImGuiText.of(name).withColor(Skin.textColor());
        ImGui.sameLine(0.0F, gap);
        float labelX = ImGui.getCursorScreenPosX();
        ImGui.dummy(label.width(), height);

        if (ImGui.isItemVisible()) {
            label.withAlpha(alpha).draw(ImGui.getWindowDrawList(), labelX, y + (height - GLYPH_HEIGHT * pixel) / 2.0F);
        }

        return picked;
    }

    private static void commitTyped() {
        editingSlider = 0;

        try {
            typedValue = Double.parseDouble(SLIDER_BOX.text().trim());
        } catch (NumberFormatException e) {
            // Not a number: the slider keeps its value
            typedValue = Double.NaN;
        }

        if (Double.isInfinite(typedValue)) typedValue = Double.NaN;
    }

    private static int fieldInk() {
        return ThemeLook.inks(TEXT_FIELD).map(ThemeLook.Inks::first).orElse(Tints.WHITE);
    }

    public static <T> boolean choice(Component name, List<T> values, ImInt index,
            Function<? super T, Component> title) {
        ImGuiBackend.requireFrame();

        int current = Math.floorMod(index.get(), values.size());
        Component shown = title.apply(values.get(current));
        String nameText = name.getString();
        Component label = nameText.isEmpty() ? shown : CommonComponents.optionNameValue(name, shown);
        ImGuiButton button = ImGuiButton.of(label).filled();

        if (!nameText.isEmpty()) button = button.withId(nameText);

        boolean clicked = button.submit();

        if (clicked) {
            int step = ImGui.getIO().getKeyShift() ? -1 : 1;
            current = Math.floorMod(current + step, values.size());
        }

        index.set(current);

        return clicked && values.size() > 1;
    }

    public static boolean beginDropdown(String id, Component preview) {
        ImGuiBackend.requireFrame();

        float pixel = GuiScales.guiPixel();
        float x = ImGui.getCursorScreenPosX();
        float y = ImGui.getCursorScreenPosY();
        float width = Math.max(ImGui.calcItemWidth(), 2.0F * ARROW_INSET * pixel);
        float height = FIELD_HEIGHT * pixel;
        String popup = "##" + id + "_list";
        int list = ImGui.getID(popup);
        boolean clicked = ImGui.invisibleButton("##" + id, width, height);
        boolean off = Skin.isLastItemDisabled();
        boolean pressingField = ImGui.isItemHovered() && ImGui.isMouseDown(ImGuiMouseButton.Left);

        if (clicked) {
            // The field opens the list and, clicked again, closes it: Dear ImGui closed it when the mouse went down
            if (reopenBlocked == list) {
                reopenBlocked = 0;
            } else {
                ImGui.openPopup(popup);
            }

            ClickSounds.play(ThemeLook.ANY_WIDGET);
        } else if (reopenBlocked == list && !ImGui.isMouseDown(ImGuiMouseButton.Left)) {
            reopenBlocked = 0;
        }

        boolean wasOpen = ImGui.isPopupOpen(popup);

        if (ImGui.isItemVisible()) {
            ImDrawList drawList = ImGui.getWindowDrawList();
            float alpha = off ? DISABLED_OPACITY : 1.0F;
            themed(DROPDOWN).withAlpha(alpha).draw(drawList, x, y, width, height);
            float arrow = ARROW_SIZE * pixel;
            themed(wasOpen ? DROPDOWN_OPEN : DROPDOWN_CLOSED).withAlpha(alpha)
                    .draw(drawList, x + width - ARROW_INSET * pixel, y + 5.0F * pixel, arrow, arrow);
            drawFitted(drawList, ImGuiText.of(preview).withColor(dropdownInks().first()).withAlpha(alpha),
                    x + FIELD_INSET * pixel, y + 4.0F * pixel, width - (FIELD_INSET + ARROW_INSET + 2.0F) * pixel);
        }

        if (!wasOpen) {
            // The list ImGui has just closed rolls back up, drawn as it was over the next few frames
            if (openList == list) {
                if (recording != null && recording.id == list) {
                    closing = recording;
                    closing.elapsed = 0.0F;
                }

                if (pressingField) reopenBlocked = list;

                openList = 0;
                recording = null;
            }

            drawClosing(list, pixel);

            return false;
        }

        // The list covers the bottom line of the field, and goes above it where there is no room below
        float listHeight = LIST_HEIGHTS.getOrDefault(list, 0.0F);
        boolean above = y + height - pixel + listHeight > ImGui.getIO().getDisplaySizeY() && y >= listHeight;
        ImGui.setNextWindowPos(x, above ? y + pixel : y + height - pixel, ImGuiCond.Always, 0.0F,
                above ? 1.0F : 0.0F);
        ImGui.setNextWindowSizeConstraints(width, 0.0F, width,
                listHeight(LIST_ROWS) * pixel);
        ImGui.pushStyleVar(ImGuiStyleVar.WindowPadding, LIST_PADDING * pixel, LIST_PADDING * pixel);
        ImGui.pushStyleVar(ImGuiStyleVar.WindowMinSize, 1.0F, 1.0F);
        ImGui.pushStyleVar(ImGuiStyleVar.PopupBorderSize, 0.0F);
        boolean open = ImGui.beginPopup(popup, ImGuiWindowFlags.NoBackground | ImGuiWindowFlags.NoScrollbar
                | ImGuiWindowFlags.NoMove);
        ImGui.popStyleVar(3);

        if (!open) return false;

        if (openList != list) {
            openList = list;
            openElapsed = 0.0F;

            if (closing != null && closing.id == list) closing = null;
        } else if (!ImGui.isWindowAppearing()) {
            // Dear ImGui hides a list on its first frame, while it measures it: the clock starts once it is drawn
            openElapsed = Math.min(LIST_OPEN_SECONDS, openElapsed + frameStep());
        }

        float listX = ImGui.getWindowPosX();
        float listY = ImGui.getWindowPosY();
        float listWidth = ImGui.getWindowWidth();
        listHeight = ImGui.getWindowHeight();
        optionWidth = width - 2.0F * LIST_PADDING * pixel;
        listOptions = 0;
        listShown = LIST_EASING.apply(openElapsed / LIST_OPEN_SECONDS);
        recording = new ListPicture(list, listX, listY, listWidth, listHeight, above, listShown);

        ImDrawList drawList = ImGui.getWindowDrawList();
        float[] clip = drawListFrame(drawList, recording, listShown, pixel);

        // Options scrolled out of the list, or not unrolled yet, do not cover its frame
        ImGui.pushClipRect(clip[0], clip[1], clip[2], clip[3], true);
        ImGui.pushStyleVar(ImGuiStyleVar.ItemSpacing, 0.0F, OPTION_GAP * pixel);

        return true;
    }

    // Draws the frame of a list unrolled to a share of its height, from its top or, above its field, from its bottom,
    // and gives the rectangle its options show in
    private static float[] drawListFrame(ImDrawList drawList, ListPicture list, float shown, float pixel) {
        float screenPixel = 1.0F / GuiScales.framebufferScale();
        float visible = Math.round(list.height * shown / screenPixel) * screenPixel;
        float top = list.above ? list.y + list.height - visible : list.y;

        // Opaque, so the field under it never shows through; only the options fade. Too short for its edges, the
        // frame is drawn as short as they allow and cut to what is unrolled
        if (visible > 0.0F) {
            float minimum = Math.min(list.height, LIST_FRAME_MIN_HEIGHT * pixel);
            float frameHeight = Math.max(visible, minimum);
            float frameTop = list.above ? top + visible - frameHeight : top;
            drawList.pushClipRect(list.x, top, list.x + list.width, top + visible, false);
            themed(DROPDOWN_LIST).draw(drawList, list.x, frameTop, list.width, frameHeight);
            drawList.popClipRect();
        }

        float clipTop = Math.max(top, list.y) + LIST_PADDING * pixel;
        float clipBottom = Math.max(clipTop, Math.min(top + visible, list.y + list.height) - LIST_PADDING * pixel);

        return new float[] {list.x, clipTop, list.x + list.width, clipBottom};
    }

    private static void drawClosing(int list, float pixel) {
        if (closing == null || closing.id != list) return;

        closing.elapsed += frameStep();

        if (closing.elapsed >= LIST_CLOSE_SECONDS) {
            closing = null;
            return;
        }

        // On the same curve as it unrolled: it starts rolling up gently, and comes to rest gently
        float shown = closing.shown * (1.0F - LIST_EASING.apply(closing.elapsed / LIST_CLOSE_SECONDS));
        // Over everything, like the list was: Dear ImGui draws popups above every window
        ImDrawList drawList = ImGui.getForegroundDrawList();
        float[] clip = drawListFrame(drawList, closing, shown, pixel);
        drawList.pushClipRect(clip[0], clip[1], clip[2], clip[3], true);

        for (OptionPicture option : closing.options) {
            drawOption(drawList, option.label, option.x, option.y, option.width, option.hovered,
                    option.alpha, pixel);
        }

        drawList.popClipRect();
    }

    // In GUI pixels, with this many options showing
    private static float listHeight(float rows) {
        return rows * OPTION_HEIGHT + Math.max(0.0F, rows - 1.0F) * OPTION_GAP + 2.0F * LIST_PADDING;
    }

    private static float frameStep() {
        return Math.min(LIST_MAX_STEP, Math.max(0.0F, ImGui.getIO().getDeltaTime()));
    }

    /** What a dropdown list showed in a frame, to draw it again as it rolls up. */
    private static final class ListPicture {
        private final int id;
        private final float x;
        private final float y;
        private final float width;
        private final float height;
        private final boolean above;
        private final float shown;
        private final List<OptionPicture> options = new ArrayList<>();
        private float elapsed;

        private ListPicture(int id, float x, float y, float width, float height, boolean above, float shown) {
            this.id = id;
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.above = above;
            this.shown = shown;
        }
    }

    private record OptionPicture(Component label, float x, float y, float width, boolean hovered, float alpha) {}

    public static boolean dropdownOption(Component label) {
        ImGuiBackend.requireFrame();

        float pixel = GuiScales.guiPixel();
        float x = ImGui.getCursorScreenPosX();
        float y = ImGui.getCursorScreenPosY();
        float height = OPTION_HEIGHT * pixel;
        boolean clicked = ImGui.invisibleButton("##" + label.getString(), optionWidth, height);
        listOptions++;
        boolean off = Skin.isLastItemDisabled();
        boolean hovered = ImGui.isItemHovered();

        if (clicked) {
            ClickSounds.play(ThemeLook.ANY_WIDGET);
            ImGui.closeCurrentPopup();
        }

        float alpha = off ? DISABLED_OPACITY : 1.0F;

        if (ImGui.isItemVisible()) {
            // Not faded: the list unrolls over the options, which stay where they are
            drawOption(ImGui.getWindowDrawList(), label, x, y, optionWidth, hovered, alpha, pixel);

            if (recording != null) recording.options.add(new OptionPicture(label, x, y, optionWidth, hovered, alpha));
        }

        return clicked;
    }

    private static void drawOption(ImDrawList drawList, Component label, float x, float y, float width,
            boolean hovered, float alpha, float pixel) {
        ThemeLook.Inks inks = dropdownInks();
        float height = OPTION_HEIGHT * pixel;

        if (hovered) {
            drawList.addRectFilled(x, y, x + width, y + height, Tints.of(inks.second(), alpha));
        }

        float bulletX = x + BULLET_INSET * pixel;
        float bulletY = y + 5.0F * pixel;
        drawList.addRectFilled(bulletX, bulletY, bulletX + BULLET_SIZE * pixel, bulletY + BULLET_SIZE * pixel,
                Tints.of(inks.first(), alpha));
        drawFitted(drawList, ImGuiText.of(label).withColor(inks.first()).withAlpha(alpha),
                x + OPTION_TEXT_INSET * pixel, y + 3.0F * pixel, width - (OPTION_TEXT_INSET + 2.0F) * pixel);
    }

    public static void endDropdown() {
        ImGuiBackend.requireFrame();

        ImGui.popStyleVar();
        ImGui.popClipRect();

        // As tall as Dear ImGui will make it next frame, to place it then before it begins
        float pixel = GuiScales.guiPixel();
        LIST_HEIGHTS.put(openList, listHeight(Math.min(listOptions, LIST_ROWS)) * pixel);
        ImGui.endPopup();
    }

    private static ThemeLook.Inks dropdownInks() {
        return ThemeLook.inks(DROPDOWN).orElseThrow(() -> new IllegalStateException("Missing dropdown colors"));
    }

    private static void drawFitted(ImDrawList drawList, ImGuiText text, float x, float y, float space) {
        if (!(space > 0.0F)) return;

        (text.width() > space ? text.scrolling(space) : text).draw(drawList, x, y);
    }

    // Text fields and areas are drawn like NPC Assembler's dialog text box: Minecraft's font, its cursor and selection
    public static boolean textField(String id, String hint, ImString value) {
        ImGuiBackend.requireFrame();

        float pixel = GuiScales.guiPixel();
        float width = Math.max(1.0F, ImGui.calcItemWidth());
        ImGuiTextBox box = box(id, value, true);
        box.setPlaceholder(hint.isEmpty() ? Component.empty() : Component.literal(hint));
        lastEnter = false;

        return submitBox(box, id, value, width, FIELD_HEIGHT * pixel);
    }

    public static boolean textArea(String id, ImString value, float width, float height) {
        Checks.requirePositive(width, "Width");
        Checks.requirePositive(height, "Height");
        ImGuiBackend.requireFrame();

        ImGuiTextBox box = box(id, value, false);
        box.setPlaceholder(Component.empty());

        return submitBox(box, id, value, width, height);
    }

    /** Whether Enter was pressed in the text field submitted last. */
    public static boolean textFieldEntered() {
        return lastEnter;
    }

    /** Whether the text field or area submitted last has the keyboard. */
    public static boolean textFieldFocused() {
        return lastFocused;
    }

    private static ImGuiTextBox box(String id, ImString value, boolean singleLine) {
        int key = ImGui.getID("##" + id);
        int frame = ImGui.getFrameCount();
        pruneBoxes(frame);
        Box entry = BOXES.computeIfAbsent(key, k -> {
            ImGuiTextBox made = new ImGuiTextBox();
            made.setSingleLine(singleLine);
            return new Box(made);
        });
        entry.lastFrame = frame;
        ImGuiTextBox box = entry.box;
        box.setCharacterLimit(Math.max(1, value.getBufferSize() - 1));

        if (!box.isFocused() && !box.text().equals(value.get())) box.setText(value.get());

        return box;
    }

    private static boolean submitBox(ImGuiTextBox box, String id, ImString value, float width, float height) {
        boolean changed = box.submit(id, width, height);

        if (changed) value.set(box.text());

        lastFocused = box.isFocused();
        lastEnter = box.consumeEnter();

        return changed;
    }

    // Forgets the boxes of fields that have not been submitted for a while
    private static void pruneBoxes(int frame) {
        if (frame - lastPrune < BOX_LIFETIME) return;

        lastPrune = frame;
        BOXES.values().removeIf(entry -> frame - entry.lastFrame > BOX_LIFETIME && !entry.box.isFocused());
    }

    private static final class Box {
        private final ImGuiTextBox box;
        private int lastFrame;

        private Box(ImGuiTextBox box) {
            this.box = box;
        }
    }

    public static boolean itemSlot(String id, ItemStack stack) {
        ImGuiBackend.requireFrame();

        float pixel = GuiScales.guiPixel();
        float size = SLOT_SIZE * pixel;
        float x = ImGui.getCursorScreenPosX();
        float y = ImGui.getCursorScreenPosY();
        boolean clicked = ImGui.invisibleButton("##" + id, size, size);
        boolean off = Skin.isLastItemDisabled();
        boolean hovered = ImGui.isItemHovered();

        if (ImGui.isItemVisible()) {
            ImDrawList drawList = ImGui.getWindowDrawList();
            themed(ITEM_SLOT).withAlpha(off ? DISABLED_OPACITY : 1.0F).draw(drawList, x, y, size, size);
            ImGuiItems.draw(drawList, stack, x + pixel, y + pixel, size - 2.0F * pixel);

            if (hovered && !off) {
                drawList.addRectFilled(x + pixel, y + pixel, x + size - pixel, y + size - pixel, SLOT_HIGHLIGHT);
            }
        }

        if (hovered) ImGuiItems.tooltip(stack);

        return clicked;
    }

    private static ImGuiSprite themed(ResourceLocation sprite) {
        return ImGuiSprite.of(ThemeLook.sprite(sprite));
    }

    public static void drawShadowed(ImDrawList drawList, ImGuiSprite sprite, float x, float y, float width,
            float height) {
        ImGuiBackend.requireFrame();

        Skin.drawShadowed(drawList, sprite, x, y, width, height);
    }
}
