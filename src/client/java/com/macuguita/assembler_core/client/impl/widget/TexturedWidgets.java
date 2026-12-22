package com.macuguita.assembler_core.client.impl.widget;

import java.util.List;
import java.util.function.Function;

import com.macuguita.assembler_core.client.api.render.ImGuiItems;
import com.macuguita.assembler_core.client.api.render.ImGuiSprite;
import com.macuguita.assembler_core.client.api.render.ImGuiText;
import com.macuguita.assembler_core.client.api.widget.ImGuiButton;
import com.macuguita.assembler_core.client.api.widget.ImGuiButtonStyle;
import com.macuguita.assembler_core.client.impl.Checks;
import com.macuguita.assembler_core.client.impl.GuiScales;
import com.macuguita.assembler_core.client.impl.ImGuiBackend;
import com.macuguita.assembler_core.client.impl.Tints;
import com.macuguita.assembler_core.client.impl.theme.ThemeLook;
import com.macuguita.imgui.ImDrawList;
import com.macuguita.imgui.flag.ImGuiCol;
import com.macuguita.imgui.flag.ImGuiCond;
import com.macuguita.imgui.flag.ImGuiStyleVar;
import com.macuguita.imgui.flag.ImGuiWindowFlags;
import com.macuguita.imgui.internal.ImGui;
import com.macuguita.imgui.type.ImBoolean;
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
    private static final float GLYPH_HEIGHT = 8.0F;
    private static final float SLOT_SIZE = 18.0F;
    private static final float FIELD_HEIGHT = 16.0F;
    private static final float FIELD_INSET = 4.0F;
    // How far below the middle of a one line field its text is
    private static final float FIELD_TEXT_DROP = 2.0F;
    private static final float SECTION_GAP = 4.0F;
    private static final float SEPARATOR_OPACITY = 0.25F;
    private static final float DISABLED_OPACITY = 0.5F;
    private static final int SLOT_HIGHLIGHT = 0x60FFFFFF;
    private static final float ARROW_SIZE = 5.0F;
    private static final float ARROW_INSET = 10.0F;
    private static final float OPTION_HEIGHT = 13.0F;
    private static final float LIST_PADDING = 3.0F;
    private static final float LIST_ROWS = 8.0F;
    private static final float BULLET_INSET = 4.0F;
    private static final float BULLET_SIZE = 2.0F;
    private static final float OPTION_TEXT_INSET = 11.0F;

    private static final ResourceLocation TOGGLE_ON = Skin.sprite("toggle_on");
    private static final ResourceLocation TOGGLE_OFF = Skin.sprite("toggle_off");
    private static final ResourceLocation ITEM_SLOT = Skin.sprite("item_slot");
    private static final ResourceLocation TEXT_FIELD = Skin.sprite("text_field");
    private static final ResourceLocation TEXT_FIELD_FOCUSED = Skin.sprite("text_field_focused");
    private static final ResourceLocation DROPDOWN = Skin.sprite("dropdown_choice");
    private static final ResourceLocation DROPDOWN_LIST = Skin.sprite("dropdown_selector");
    private static final ResourceLocation DROPDOWN_CLOSED = Skin.sprite("dropdown1");
    private static final ResourceLocation DROPDOWN_OPEN = Skin.sprite("dropdown2");
    private static final Style TITLE_STYLE = titleStyle();

    // The width of the list being submitted and the height of the last one. Only one can be open at a time
    private static float optionWidth;
    private static float listHeight;

    private TexturedWidgets() {}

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
        float arrowSize = 5.0F * pixel;
        float arrowIndent = arrowSize + SECTION_GAP * pixel;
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
        float centerY = y + GLYPH_HEIGHT * pixel / 2.0F;
        float half = arrowSize / 2.0F;

        if (open.get()) {
            drawList.addTriangleFilled(x, centerY - half * 0.5F, x + arrowSize, centerY - half * 0.5F,
                    x + half, centerY + half * 0.7F, color);
        } else {
            drawList.addTriangleFilled(x + half * 0.3F, centerY - half, x + arrowSize, centerY,
                    x + half * 0.3F, centerY + half, color);
        }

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
        boolean clicked = ImGui.invisibleButton(label.isEmpty() ? "##toggle" : "##" + label, width, height);
        boolean off = Skin.isLastItemDisabled();

        if (clicked) {
            value.set(!value.get());
            ClickSounds.play(ThemeLook.ANY_WIDGET);
        }

        if (ImGui.isItemVisible()) {
            ImDrawList drawList = ImGui.getWindowDrawList();
            float alpha = off ? DISABLED_OPACITY : 1.0F;
            text.withAlpha(alpha).draw(drawList, x, y + (height - GLYPH_HEIGHT * pixel) / 2.0F);
            ImGuiSprite switchSprite = themed(value.get() ? TOGGLE_ON : TOGGLE_OFF);
            switchSprite.withAlpha(alpha)
                    .draw(drawList, x + width - SWITCH_WIDTH * pixel, y + (height - SWITCH_HEIGHT * pixel) / 2.0F,
                            SWITCH_WIDTH * pixel, SWITCH_HEIGHT * pixel);
        }

        return clicked;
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
        boolean clicked = ImGui.invisibleButton("##" + id, width, height);
        boolean off = Skin.isLastItemDisabled();

        if (clicked) {
            ImGui.openPopup(popup);
            ClickSounds.play(ThemeLook.ANY_WIDGET);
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

        if (!wasOpen) return false;

        // The list covers the bottom line of the field, and goes above it where there is no room below
        boolean above = y + height - pixel + listHeight > ImGui.getIO().getDisplaySizeY() && y >= listHeight;
        ImGui.setNextWindowPos(x, above ? y + pixel : y + height - pixel, ImGuiCond.Always, 0.0F,
                above ? 1.0F : 0.0F);
        ImGui.setNextWindowSizeConstraints(width, 0.0F, width,
                (LIST_ROWS * OPTION_HEIGHT + 2.0F * LIST_PADDING) * pixel);
        ImGui.pushStyleVar(ImGuiStyleVar.WindowPadding, LIST_PADDING * pixel, LIST_PADDING * pixel);
        ImGui.pushStyleVar(ImGuiStyleVar.WindowMinSize, 1.0F, 1.0F);
        ImGui.pushStyleVar(ImGuiStyleVar.PopupBorderSize, 0.0F);
        boolean open = ImGui.beginPopup(popup, ImGuiWindowFlags.NoBackground | ImGuiWindowFlags.NoScrollbar
                | ImGuiWindowFlags.NoMove);
        ImGui.popStyleVar(3);

        if (!open) return false;

        float listX = ImGui.getWindowPosX();
        float listY = ImGui.getWindowPosY();
        float listWidth = ImGui.getWindowWidth();
        listHeight = ImGui.getWindowHeight();
        optionWidth = width - 2.0F * LIST_PADDING * pixel;

        ImDrawList drawList = ImGui.getWindowDrawList();
        drawList.pushClipRectFullScreen();
        themed(DROPDOWN_LIST).draw(drawList, listX, listY, listWidth, listHeight);
        drawList.popClipRect();

        // Options scrolled out of the list do not cover its frame
        ImGui.pushClipRect(listX, listY + LIST_PADDING * pixel, listX + listWidth,
                listY + listHeight - LIST_PADDING * pixel, true);
        ImGui.pushStyleVar(ImGuiStyleVar.ItemSpacing, 0.0F, 0.0F);

        return true;
    }

    public static boolean dropdownOption(Component label) {
        ImGuiBackend.requireFrame();

        float pixel = GuiScales.guiPixel();
        float x = ImGui.getCursorScreenPosX();
        float y = ImGui.getCursorScreenPosY();
        float height = OPTION_HEIGHT * pixel;
        boolean clicked = ImGui.invisibleButton("##" + label.getString(), optionWidth, height);
        boolean off = Skin.isLastItemDisabled();
        boolean hovered = ImGui.isItemHovered();

        if (clicked) {
            ClickSounds.play(ThemeLook.ANY_WIDGET);
            ImGui.closeCurrentPopup();
        }

        if (ImGui.isItemVisible()) {
            ImDrawList drawList = ImGui.getWindowDrawList();
            ThemeLook.Inks inks = dropdownInks();
            float alpha = off ? DISABLED_OPACITY : 1.0F;

            if (hovered) {
                drawList.addRectFilled(x, y, x + optionWidth, y + height, Tints.of(inks.second(), 1.0F));
            }

            float bulletX = x + BULLET_INSET * pixel;
            float bulletY = y + 5.0F * pixel;
            drawList.addRectFilled(bulletX, bulletY, bulletX + BULLET_SIZE * pixel, bulletY + BULLET_SIZE * pixel,
                    Tints.of(inks.first(), alpha));
            drawFitted(drawList, ImGuiText.of(label).withColor(inks.first()).withAlpha(alpha),
                    x + OPTION_TEXT_INSET * pixel, y + 3.0F * pixel,
                    optionWidth - (OPTION_TEXT_INSET + 2.0F) * pixel);
        }

        return clicked;
    }

    public static void endDropdown() {
        ImGuiBackend.requireFrame();

        ImGui.popStyleVar();
        ImGui.popClipRect();
        ImGui.endPopup();
    }

    private static ThemeLook.Inks dropdownInks() {
        return ThemeLook.inks(DROPDOWN).orElseThrow(() -> new IllegalStateException("Missing dropdown colors"));
    }

    private static void drawFitted(ImDrawList drawList, ImGuiText text, float x, float y, float space) {
        if (!(space > 0.0F)) return;

        (text.width() > space ? text.scrolling(space) : text).draw(drawList, x, y);
    }

    public static boolean textField(String id, String hint, ImString value) {
        ImGuiBackend.requireFrame();

        String label = "##" + id;
        float x = ImGui.getCursorScreenPosX();
        float y = ImGui.getCursorScreenPosY();
        float pixel = GuiScales.guiPixel();
        float width = ImGui.calcItemWidth();
        // As tall as its font needs, but at least as tall as the Assembler's fields
        float height = Math.max(ImGui.getFrameHeight(), FIELD_HEIGHT * pixel);
        // ImGui centers the text in its input, so the input is shorter than the frame and sits at its bottom
        float paddingY = Math.max(0.0F, (height - ImGui.getFontSize()) / 2.0F - FIELD_TEXT_DROP * pixel);
        float above = height - ImGui.getFontSize() - 2.0F * paddingY;
        boolean focused = ImGui.getActiveID() == ImGui.getID(label);

        if (width > 0.0F && ImGui.isRectVisible(width, height)) {
            ImGuiSprite frame = themed(focused ? TEXT_FIELD_FOCUSED : TEXT_FIELD);
            frame.draw(ImGui.getWindowDrawList(), x, y, width, height);
        }

        // The group keeps the item as big as the frame for what comes after it
        ImGui.beginGroup();

        // A click on the part of the frame above the input still starts typing
        if (!focused && ImGui.isMouseClicked(0) && ImGui.isWindowHovered()
                && ImGui.isMouseHoveringRect(x, y, x + width, y + above)) {
            ImGui.setKeyboardFocusHere();
        }

        ImGui.setCursorScreenPos(x, y + above);
        pushFieldStyle(FIELD_INSET * pixel, paddingY);

        try {
            return ImGui.inputTextWithHint(label, hint, value);
        } finally {
            popFieldStyle();
            ImGui.endGroup();
        }
    }

    public static boolean textArea(String id, ImString value, float width, float height) {
        Checks.requirePositive(width, "Width");
        Checks.requirePositive(height, "Height");
        ImGuiBackend.requireFrame();

        float pixel = GuiScales.guiPixel();
        String label = "##" + id;
        boolean focused = ImGui.getActiveID() == ImGui.getID(label);

        if (ImGui.isRectVisible(width, height)) {
            ImGuiSprite frame = themed(focused ? TEXT_FIELD_FOCUSED : TEXT_FIELD);
            frame.draw(ImGui.getWindowDrawList(), ImGui.getCursorScreenPosX(), ImGui.getCursorScreenPosY(), width,
                    height);
        }

        pushFieldStyle(FIELD_INSET * pixel, FIELD_INSET * pixel);

        try {
            return ImGui.inputTextMultiline(label, value, width, height);
        } finally {
            popFieldStyle();
        }
    }

    // Only the text and the cursor are ImGui's, over the textured frame
    private static void pushFieldStyle(float paddingX, float paddingY) {
        ImGui.pushStyleColor(ImGuiCol.FrameBg, 0);
        ImGui.pushStyleColor(ImGuiCol.FrameBgHovered, 0);
        ImGui.pushStyleColor(ImGuiCol.FrameBgActive, 0);
        ImGui.pushStyleColor(ImGuiCol.ScrollbarBg, 0);
        ThemeLook.Inks inks = ThemeLook.inks(TEXT_FIELD)
                .orElseThrow(() -> new IllegalStateException("Missing text field colors"));
        ImGui.pushStyleColor(ImGuiCol.Text, Tints.of(inks.first(), 1.0F));
        ImGui.pushStyleColor(ImGuiCol.TextDisabled, Tints.of(inks.second(), 1.0F));
        ImGui.pushStyleVar(ImGuiStyleVar.FrameBorderSize, 0.0F);
        ImGui.pushStyleVar(ImGuiStyleVar.FramePadding, paddingX, paddingY);
    }

    private static void popFieldStyle() {
        ImGui.popStyleVar(2);
        ImGui.popStyleColor(6);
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
