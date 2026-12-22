package com.macuguita.assembler_core.client.api.picker;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.IntConsumer;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.macuguita.assembler_core.client.api.ImGuiScaling;
import com.macuguita.assembler_core.client.api.ImGuiScreen;
import com.macuguita.assembler_core.client.api.render.ImGuiSprite;
import com.macuguita.assembler_core.client.api.render.ImGuiText;
import com.macuguita.assembler_core.client.api.render.ImGuiTexture;
import com.macuguita.assembler_core.client.api.render.ImGuiTextures;
import com.macuguita.assembler_core.client.api.theme.ImGuiTheme;
import com.macuguita.assembler_core.client.api.widget.ImGuiButton;
import com.macuguita.assembler_core.client.api.widget.ImGuiWidgets;
import com.macuguita.assembler_core.client.impl.widget.Skin;
import com.macuguita.imgui.ImDrawList;
import com.macuguita.imgui.ImGui;
import com.macuguita.imgui.flag.ImGuiMouseButton;
import com.macuguita.imgui.flag.ImGuiStyleVar;
import com.macuguita.imgui.flag.ImGuiWindowFlags;
import com.macuguita.imgui.type.ImString;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

/**
 * An HSV color picker opened over another screen, as NPC Assembler draws it: a saturation and brightness square, a hue
 * bar, the last ten colors confirmed (kept between games), the old and new colors side by side and a hex field.
 * Clicking outside it cancels.
 */
public final class ColorPickerScreen extends ImGuiScreen {
    private static final Logger LOGGER = LogUtils.getLogger();
    // The frame, drawn 1:1 on GUI pixels; the positions below are those of its dark wells
    private static final ResourceLocation FRAME = Skin.sprite("textures/gui/picker/color_picker.png");
    private static final ResourceLocation SELECTORS = Skin.sprite("textures/gui/picker/color_selectors.png");
    private static final int FRAME_W = 158;
    private static final int FRAME_H = 175;
    private static final int SELECTORS_W = 10;
    private static final int SELECTORS_H = 19;
    private static final int SQUARE_X = 10;
    private static final int SQUARE_Y = 17;
    private static final int SQUARE_SIZE = 112;
    private static final int BAR_X = 132;
    private static final int BAR_Y = 17;
    private static final int BAR_W = 12;
    private static final int BAR_H = 112;
    private static final int ARROW_X = 145;
    private static final int ARROW_W = 8;
    // Parts of color_selectors.png
    private static final int RING_SIZE = 4;
    private static final int RING_BLACK_V = 1;
    private static final int RING_WHITE_V = 6;
    private static final int ARROW_U = 1;
    private static final int ARROW_V = 13;
    private static final int ARROW_H = 5;
    private static final int TITLE_COLOR = 0x404040;
    private static final int FIELD_H = 16;
    private static final int HISTORY_X = 6;
    private static final int HISTORY_Y = 136;
    private static final int HISTORY_SIZE = 12;
    private static final int HISTORY_PITCH = 15;
    private static final int HISTORY_LENGTH = 10;
    private static final int EMPTY_HISTORY = 0x464646;
    private static final int BOTTOM_Y = 154;
    private static final int COMPARE_X = 6;
    private static final int COMPARE_W = 34;
    private static final int HASH_X = 44;
    private static final int HEX_X = 50;
    private static final int HEX_W = 66;
    private static final int OK_X = 122;
    private static final int OK_W = 29;

    private static final List<Integer> HISTORY = new ArrayList<>();
    private static boolean historyLoaded;

    private final Screen parent;
    private final IntConsumer onPick;
    private final int oldColor;
    private final ImString hexField = new ImString(7);
    private float hue;
    private float saturation;
    private float brightness;
    private boolean draggingSquare;
    private boolean draggingHue;
    private @Nullable Runnable pending;

    /**
     * Creates a color picker.
     *
     * @param parent the screen to go back to
     * @param startColor the color it starts on, as {@code 0xRRGGBB}
     * @param onPick what to do with the color confirmed, as {@code 0xRRGGBB}
     */
    public ColorPickerScreen(Screen parent, int startColor, IntConsumer onPick) {
        super(Component.translatable("assembler_core.color_picker.title"));
        this.parent = Objects.requireNonNull(parent, "parent");
        this.onPick = Objects.requireNonNull(onPick, "onPick");
        this.oldColor = startColor & 0xFFFFFF;
        setFromRgb(startColor);
        syncHex();
    }

    /**
     * @return the last colors confirmed in any color picker, newest first, as {@code 0xRRGGBB}
     */
    public static List<Integer> history() {
        loadHistory();

        return List.copyOf(HISTORY);
    }

    @Override
    public ImGuiTheme theme() {
        return parent instanceof ImGuiScreen screen ? screen.theme() : ImGuiPickerScreen.DEFAULT_THEME;
    }

    @Override
    public boolean drawsBackground() {
        return !(parent instanceof ImGuiPickerScreen.Backdrop);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderImGui() {
        ImGuiPickerScreen.renderBackdrop(parent);

        float unit = ImGuiScaling.guiPixel();
        float frameW = FRAME_W * unit;
        float frameH = FRAME_H * unit;
        // On whole GUI pixels, so that the pixel art stays sharp
        float left = (float) Math.floor((ImGui.getIO().getDisplaySizeX() - frameW) / 2.0F / unit) * unit;
        float top = (float) Math.floor((ImGui.getIO().getDisplaySizeY() - frameH) / 2.0F / unit) * unit;
        ImGui.setNextWindowPos(left, top);
        ImGui.setNextWindowSize(frameW, frameH);
        ImGui.pushStyleVar(ImGuiStyleVar.WindowPadding, 0.0F, 0.0F);
        ImGui.pushStyleVar(ImGuiStyleVar.WindowBorderSize, 0.0F);
        ImGui.pushStyleVar(ImGuiStyleVar.ItemSpacing, 0.0F, 0.0F);
        int flags = ImGuiWindowFlags.NoDecoration | ImGuiWindowFlags.NoMove | ImGuiWindowFlags.NoBackground
                | ImGuiWindowFlags.NoSavedSettings | ImGuiWindowFlags.NoScrollbar
                | ImGuiWindowFlags.NoScrollWithMouse;

        if (ImGui.begin("##color_picker", flags)) {
            ImDrawList drawList = ImGui.getWindowDrawList();
            ImGuiWidgets.drawShadowed(drawList, ImGuiSprite.ofTexture(FRAME), left, top, frameW, frameH);
            ImGuiText.of(title).withColor(TITLE_COLOR).draw(drawList, left + 5.0F * unit, top + 5.0F * unit);

            renderSquareAndHue(drawList, left, top, unit);
            renderHistory(drawList, left, top, unit);
            renderBottomBar(drawList, left, top, unit);

            if (ImGui.isMouseClicked(ImGuiMouseButton.Left)
                    && !ImGui.isMouseHoveringRect(left, top, left + frameW, top + frameH)) {
                pending = this::onClose;
            }
        }

        ImGui.end();
        ImGui.popStyleVar(3);

        if (pending != null) {
            Runnable action = pending;
            pending = null;
            action.run();
        }
    }

    private static void spot(float left, float top, float unit, float x, float y) {
        ImGui.setCursorScreenPos(left + x * unit, top + y * unit);
    }

    // A part of color_selectors.png, in its pixels
    private static void drawSelector(ImDrawList drawList, float x, float y, float unit, int u, int v, int w, int h) {
        ImGuiTexture texture = ImGuiTextures.of(SELECTORS);
        float du = texture.u1() - texture.u0();
        float dv = texture.v1() - texture.v0();
        drawList.addImage(texture.textureId(), x, y, x + w * unit, y + h * unit,
                texture.u0() + du * u / SELECTORS_W, texture.v0() + dv * v / SELECTORS_H,
                texture.u0() + du * (u + w) / SELECTORS_W, texture.v0() + dv * (v + h) / SELECTORS_H);
    }

    private void renderSquareAndHue(ImDrawList drawList, float left, float top, float unit) {
        float x0 = left + SQUARE_X * unit;
        float y0 = top + SQUARE_Y * unit;
        float square = SQUARE_SIZE * unit;

        spot(left, top, unit, SQUARE_X, SQUARE_Y);
        ImGui.invisibleButton("##sv_square", square, square);

        if (ImGui.isItemActive() || ImGui.isItemHovered() && ImGui.isMouseClicked(ImGuiMouseButton.Left)) {
            draggingSquare = true;
        }

        if (draggingSquare) {
            if (ImGui.isMouseDown(ImGuiMouseButton.Left)) {
                saturation = clamp((ImGui.getMousePosX() - x0) / unit / (SQUARE_SIZE - 1));
                brightness = 1.0F - clamp((ImGui.getMousePosY() - y0) / unit / (SQUARE_SIZE - 1));
                syncHex();
            } else {
                draggingSquare = false;
            }
        }

        int pureHue = hsvToRgb(hue, 1.0F, 1.0F);
        drawList.addRectFilledMultiColor(x0, y0, x0 + square, y0 + square, packed(0xFFFFFFFF),
                packed(0xFF000000 | pureHue), packed(0xFF000000 | pureHue), packed(0xFFFFFFFF));
        drawList.addRectFilledMultiColor(x0, y0, x0 + square, y0 + square, 0, 0, packed(0xFF000000),
                packed(0xFF000000));

        // The round selector: black on light colors, white on dark ones, kept inside the well
        float pointX = x0 + Math.round(saturation * (SQUARE_SIZE - 1)) * unit;
        float pointY = y0 + Math.round((1.0F - brightness) * (SQUARE_SIZE - 1)) * unit;
        drawList.pushClipRect(x0, y0, x0 + square, y0 + square, true);
        drawSelector(drawList, pointX - RING_SIZE / 2 * unit, pointY - RING_SIZE / 2 * unit, unit, 1,
                isLight(rgb()) ? RING_BLACK_V : RING_WHITE_V, RING_SIZE, RING_SIZE);
        drawList.popClipRect();

        // The hue bar: red at the top, then magenta, blue, cyan, green, yellow, and red at the bottom
        float hx0 = left + BAR_X * unit;
        float hy0 = top + BAR_Y * unit;
        spot(left, top, unit, BAR_X, BAR_Y - 2);
        ImGui.invisibleButton("##hue_bar", (ARROW_X + ARROW_W - BAR_X + 1) * unit, (BAR_H + 4) * unit);

        if (ImGui.isItemActive() || ImGui.isItemHovered() && ImGui.isMouseClicked(ImGuiMouseButton.Left)) {
            draggingHue = true;
        }

        if (draggingHue) {
            if (ImGui.isMouseDown(ImGuiMouseButton.Left)) {
                int row = Math.max(0, Math.min(BAR_H - 1, Math.round((ImGui.getMousePosY() - hy0) / unit)));
                hue = hueAt(row);
                syncHex();
            } else {
                draggingHue = false;
            }
        }

        for (int row = 0; row < BAR_H; row++) {
            drawList.addRectFilled(hx0, hy0 + row * unit, hx0 + BAR_W * unit, hy0 + (row + 1) * unit,
                    packed(0xFF000000 | hsvToRgb(hueAt(row), 1.0F, 1.0F)));
        }

        float arrowY = hy0 + (hueRow() - ARROW_H / 2) * unit;
        drawSelector(drawList, left + ARROW_X * unit, arrowY, unit, ARROW_U, ARROW_V, ARROW_W, ARROW_H);
    }

    private static float hueAt(int row) {
        return positiveModulo(1.0F - row / (float) (BAR_H - 1));
    }

    private int hueRow() {
        return Math.round((hue == 0.0F ? 0.0F : 1.0F - hue) * (BAR_H - 1));
    }

    private void renderHistory(ImDrawList drawList, float left, float top, float unit) {
        List<Integer> colors = history();
        float size = HISTORY_SIZE * unit;

        for (int i = 0; i < HISTORY_LENGTH; i++) {
            float x = left + (HISTORY_X + i * HISTORY_PITCH) * unit;
            float y = top + HISTORY_Y * unit;
            boolean hasColor = i < colors.size();
            spot(left, top, unit, HISTORY_X + i * HISTORY_PITCH, HISTORY_Y);
            boolean clicked = ImGui.invisibleButton("##history_" + i, size, size);
            int fill = hasColor ? colors.get(i) : EMPTY_HISTORY;
            drawList.addRectFilled(x, y, x + size, y + size, packed(0xFF000000));
            drawList.addRectFilled(x + unit, y + unit, x + size - unit, y + size - unit, packed(0xFF000000 | fill));

            if (hasColor && ImGui.isItemHovered()) {
                drawList.addRect(x, y, x + size, y + size, packed(0xFFFFFFFF), 0.0F, 0, unit);
            }

            if (hasColor && clicked) {
                setFromRgb(colors.get(i));
                syncHex();
            }
        }
    }

    private void renderBottomBar(ImDrawList drawList, float left, float top, float unit) {
        float h = FIELD_H * unit;
        float x = left + COMPARE_X * unit;
        float y = top + BOTTOM_Y * unit;
        float compareW = COMPARE_W * unit;
        float middle = x + compareW / 2.0F;
        drawList.addRectFilled(x, y, x + compareW, y + h, packed(0xFF000000));
        drawList.addRectFilled(x + unit, y + unit, middle, y + h - unit, packed(0xFF000000 | oldColor));
        drawList.addRectFilled(middle, y + unit, x + compareW - unit, y + h - unit, packed(0xFF000000 | rgb()));
        ImGuiText.of(Component.literal("#")).withColor(TITLE_COLOR)
                .draw(drawList, left + HASH_X * unit, top + (BOTTOM_Y + 4) * unit);

        spot(left, top, unit, HEX_X, BOTTOM_Y);
        ImGui.setNextItemWidth(HEX_W * unit);

        if (ImGuiWidgets.textField("hex", hexField)) {
            String raw = hexField.get().replaceAll("[^0-9A-Fa-f]", "");

            if (raw.length() > 6) raw = raw.substring(0, 6);

            if (!raw.equals(hexField.get())) hexField.set(raw);

            if (raw.length() == 6) setFromRgb(Integer.parseInt(raw, 16));
        }

        boolean enter = ImGuiWidgets.textFieldEntered();
        spot(left, top, unit, OK_X, BOTTOM_Y);

        if (ImGuiButton.of(Component.translatable("assembler_core.color_picker.ok"))
                .withSize(OK_W * unit, h)
                .withId("color_ok")
                .submit() || enter) {
            pending = this::confirm;
        }
    }

    private void confirm() {
        int picked = rgb();
        remember(picked);
        onClose();
        onPick.accept(picked);
    }

    private int rgb() {
        return hsvToRgb(hue, saturation, brightness);
    }

    private void syncHex() {
        hexField.set(String.format(Locale.ROOT, "%06X", rgb()));
    }

    private void setFromRgb(int color) {
        float red = (color >> 16 & 0xFF) / 255.0F;
        float green = (color >> 8 & 0xFF) / 255.0F;
        float blue = (color & 0xFF) / 255.0F;
        float max = Math.max(red, Math.max(green, blue));
        float min = Math.min(red, Math.min(green, blue));
        float delta = max - min;
        brightness = max;
        saturation = max == 0.0F ? 0.0F : delta / max;

        if (delta == 0.0F) return;

        float sixths;

        if (max == red) {
            sixths = (green - blue) / delta;
        } else if (max == green) {
            sixths = 2.0F + (blue - red) / delta;
        } else {
            sixths = 4.0F + (red - green) / delta;
        }

        hue = positiveModulo(sixths / 6.0F);
    }

    // Like Minecraft's Mth.hsvToRgb, as 0xRRGGBB
    private static int hsvToRgb(float hue, float saturation, float value) {
        int sector = (int) (hue * 6.0F) % 6;
        float fraction = hue * 6.0F - (float) Math.floor(hue * 6.0F);
        float p = value * (1.0F - saturation);
        float q = value * (1.0F - fraction * saturation);
        float t = value * (1.0F - (1.0F - fraction) * saturation);
        float r;
        float g;
        float b;

        switch (sector) {
            case 0 -> { r = value; g = t; b = p; }
            case 1 -> { r = q; g = value; b = p; }
            case 2 -> { r = p; g = value; b = t; }
            case 3 -> { r = p; g = q; b = value; }
            case 4 -> { r = t; g = p; b = value; }
            default -> { r = value; g = p; b = q; }
        }

        return channel(r) << 16 | channel(g) << 8 | channel(b);
    }

    private static int channel(float value) {
        return Math.max(0, Math.min(255, (int) (value * 255.0F)));
    }

    private static float positiveModulo(float value) {
        return (value % 1.0F + 1.0F) % 1.0F;
    }

    private static float clamp(float value) {
        return Math.max(0.0F, Math.min(1.0F, value));
    }

    private static boolean isLight(int color) {
        int red = color >> 16 & 0xFF;
        int green = color >> 8 & 0xFF;
        int blue = color & 0xFF;

        return red * 0.299F + green * 0.587F + blue * 0.114F > 127.5F;
    }

    private static int packed(int argb) {
        return (argb & 0xFF00FF00) | (argb >> 16 & 0xFF) | (argb & 0xFF) << 16;
    }

    private static Path historyFile() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("assembler_core").resolve("color_history.json");
    }

    private static void loadHistory() {
        if (historyLoaded) return;

        historyLoaded = true;
        Path path = historyFile();

        if (!Files.isRegularFile(path)) return;

        try {
            for (JsonElement element : JsonParser.parseString(Files.readString(path)).getAsJsonArray()) {
                if (HISTORY.size() < HISTORY_LENGTH) HISTORY.add(element.getAsInt() & 0xFFFFFF);
            }
        } catch (IOException | RuntimeException e) {
            LOGGER.warn("Could not read the color history", e);
        }
    }

    private static void remember(int color) {
        loadHistory();
        Integer rgb = color & 0xFFFFFF;
        HISTORY.remove(rgb);
        HISTORY.add(0, rgb);

        while (HISTORY.size() > HISTORY_LENGTH) HISTORY.remove(HISTORY.size() - 1);

        JsonArray array = new JsonArray();
        HISTORY.forEach(array::add);
        Path path = historyFile();

        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, array.toString());
        } catch (IOException e) {
            LOGGER.warn("Could not save the color history", e);
        }
    }

    @Override
    public void onClose() {
        if (minecraft != null) minecraft.setScreen(parent);
    }
}
