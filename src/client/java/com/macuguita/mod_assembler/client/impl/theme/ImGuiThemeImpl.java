package com.macuguita.mod_assembler.client.impl.theme;

import java.util.Objects;

import com.macuguita.mod_assembler.client.api.theme.ImGuiTheme;
import com.macuguita.mod_assembler.client.impl.GuiScales;
import com.macuguita.mod_assembler.client.impl.ImGuiBackend;
import com.macuguita.mod_assembler.client.impl.Tints;
import imgui.ImFont;
import imgui.ImGui;
import imgui.ImGuiStyle;
import imgui.ImVec4;
import imgui.flag.ImGuiCol;
import imgui.flag.ImGuiStyleVar;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.Nullable;

/**
 * The built-in themes. Both push the same colors and variables, so that either one can be nested in the other.
 */
@ApiStatus.Internal
public enum ImGuiThemeImpl implements ImGuiTheme {
    ASSEMBLER,
    DEAR_IMGUI;

    private static final int BLACK = 0x000000;
    private static final int WHITE = 0xFFFFFF;
    private static final int DISABLED = 0xA0A0A0;
    private static final int DARK = 0x2E2E2E;
    private static final int MENU = 0x464646;
    private static final int BUTTON = 0x717171;
    private static final int BUTTON_HOVERED = 0x868686;
    private static final int BUTTON_ACTIVE = 0x5A5A5A;
    private static final int FIELD = 0x767676;
    private static final int FIELD_HOVERED = 0x828282;
    private static final int GRAB = 0xC6C6C6;
    private static final int BLUE = 0x2962E6;
    private static final int LIGHT_BLUE = 0x53A0FF;

    // Each color with the Assembler value as 0xRRGGBB and its opacity
    private static final Color[] COLORS = {
            new Color(ImGuiCol.Text, WHITE, 1.0F),
            new Color(ImGuiCol.TextDisabled, DISABLED, 1.0F),
            new Color(ImGuiCol.WindowBg, MENU, 1.0F),
            new Color(ImGuiCol.ChildBg, BLACK, 0.0F),
            new Color(ImGuiCol.PopupBg, MENU, 1.0F),
            new Color(ImGuiCol.Border, BLACK, 1.0F),
            new Color(ImGuiCol.BorderShadow, BLACK, 0.0F),
            new Color(ImGuiCol.FrameBg, FIELD, 1.0F),
            new Color(ImGuiCol.FrameBgHovered, FIELD_HOVERED, 1.0F),
            new Color(ImGuiCol.FrameBgActive, BUTTON_ACTIVE, 1.0F),
            new Color(ImGuiCol.TitleBg, DARK, 1.0F),
            new Color(ImGuiCol.TitleBgActive, DARK, 1.0F),
            new Color(ImGuiCol.TitleBgCollapsed, DARK, 0.8F),
            new Color(ImGuiCol.MenuBarBg, DARK, 1.0F),
            new Color(ImGuiCol.ScrollbarBg, DARK, 1.0F),
            new Color(ImGuiCol.ScrollbarGrab, BUTTON, 1.0F),
            new Color(ImGuiCol.ScrollbarGrabHovered, BUTTON_HOVERED, 1.0F),
            new Color(ImGuiCol.ScrollbarGrabActive, GRAB, 1.0F),
            new Color(ImGuiCol.CheckMark, WHITE, 1.0F),
            new Color(ImGuiCol.SliderGrab, GRAB, 1.0F),
            new Color(ImGuiCol.SliderGrabActive, WHITE, 1.0F),
            new Color(ImGuiCol.Button, BUTTON, 1.0F),
            new Color(ImGuiCol.ButtonHovered, BUTTON_HOVERED, 1.0F),
            new Color(ImGuiCol.ButtonActive, BUTTON_ACTIVE, 1.0F),
            new Color(ImGuiCol.Header, BLUE, 0.6F),
            new Color(ImGuiCol.HeaderHovered, BLUE, 0.8F),
            new Color(ImGuiCol.HeaderActive, BLUE, 1.0F),
            new Color(ImGuiCol.Separator, BLACK, 1.0F),
            new Color(ImGuiCol.SeparatorHovered, LIGHT_BLUE, 0.8F),
            new Color(ImGuiCol.SeparatorActive, LIGHT_BLUE, 1.0F),
            new Color(ImGuiCol.ResizeGrip, BLUE, 0.4F),
            new Color(ImGuiCol.ResizeGripHovered, BLUE, 0.8F),
            new Color(ImGuiCol.ResizeGripActive, BLUE, 1.0F),
            new Color(ImGuiCol.Tab, DARK, 1.0F),
            new Color(ImGuiCol.TabHovered, BLUE, 1.0F),
            new Color(ImGuiCol.TabActive, BUTTON, 1.0F),
            new Color(ImGuiCol.TabUnfocused, DARK, 1.0F),
            new Color(ImGuiCol.TabUnfocusedActive, BUTTON_ACTIVE, 1.0F),
            new Color(ImGuiCol.PlotHistogram, BLUE, 1.0F),
            new Color(ImGuiCol.TableHeaderBg, DARK, 1.0F),
            new Color(ImGuiCol.TableBorderStrong, BLACK, 1.0F),
            new Color(ImGuiCol.TableBorderLight, DARK, 1.0F),
            new Color(ImGuiCol.TextSelectedBg, BLUE, 0.6F),
            new Color(ImGuiCol.NavHighlight, LIGHT_BLUE, 1.0F),
            new Color(ImGuiCol.ModalWindowDimBg, BLACK, 0.63F),
    };

    // Dear ImGui's own style, read at the start of every frame
    private static final ImVec4[] BASE_COLORS = new ImVec4[COLORS.length];
    private static final float[] BASE_ROUNDING = new float[7];
    private static final float[] BASE_BORDERS = new float[3];
    private static final float[] BASE_SPACING = new float[7];

    private static final int[] ROUNDING_VARS = {
            ImGuiStyleVar.WindowRounding, ImGuiStyleVar.ChildRounding, ImGuiStyleVar.PopupRounding,
            ImGuiStyleVar.FrameRounding, ImGuiStyleVar.ScrollbarRounding, ImGuiStyleVar.GrabRounding,
            ImGuiStyleVar.TabRounding};
    private static final int[] BORDER_VARS = {
            ImGuiStyleVar.WindowBorderSize, ImGuiStyleVar.PopupBorderSize, ImGuiStyleVar.FrameBorderSize};
    private static final int VAR_COUNT = ROUNDING_VARS.length + BORDER_VARS.length + 4;

    // The font in use at the start of every frame, which is Dear ImGui's default one
    @Nullable
    private static ImFont baseFont;

    static {
        for (int i = 0; i < BASE_COLORS.length; i++) {
            BASE_COLORS[i] = new ImVec4();
        }
    }

    private record Color(int index, int rgb, float alpha) {}

    // Called at the start of a frame, while no theme is pushed
    public static void captureBaseStyle() {
        ImGuiStyle style = ImGui.getStyle();
        baseFont = ImGui.getFont();

        for (int i = 0; i < COLORS.length; i++) {
            style.getColor(COLORS[i].index(), BASE_COLORS[i]);
        }

        BASE_ROUNDING[0] = style.getWindowRounding();
        BASE_ROUNDING[1] = style.getChildRounding();
        BASE_ROUNDING[2] = style.getPopupRounding();
        BASE_ROUNDING[3] = style.getFrameRounding();
        BASE_ROUNDING[4] = style.getScrollbarRounding();
        BASE_ROUNDING[5] = style.getGrabRounding();
        BASE_ROUNDING[6] = style.getTabRounding();
        BASE_BORDERS[0] = style.getWindowBorderSize();
        BASE_BORDERS[1] = style.getPopupBorderSize();
        BASE_BORDERS[2] = style.getFrameBorderSize();
        BASE_SPACING[0] = style.getWindowPaddingX();
        BASE_SPACING[1] = style.getWindowPaddingY();
        BASE_SPACING[2] = style.getFramePaddingX();
        BASE_SPACING[3] = style.getFramePaddingY();
        BASE_SPACING[4] = style.getItemSpacingX();
        BASE_SPACING[5] = style.getItemSpacingY();
        BASE_SPACING[6] = style.getScrollbarSize();
    }

    @Override
    public void push() {
        ImGuiBackend.requireFrame();

        if (this == ASSEMBLER) {
            pushAssembler();
        } else {
            pushBase();
            ImGui.pushFont(Objects.requireNonNull(baseFont, "base font"));
        }

        // Nothing of a surrounding theme's sprites carries over into these
        ThemeLook.push(ThemeLook.NONE);
    }

    @Override
    public void pop() {
        ImGuiBackend.requireFrame();
        ThemeLook.pop();

        if (this == DEAR_IMGUI) ImGui.popFont();

        ImGui.popStyleVar(VAR_COUNT);
        ImGui.popStyleColor(COLORS.length);
    }

    private static void pushAssembler() {
        for (Color color : COLORS) {
            ImGui.pushStyleColor(color.index(), Tints.of(color.rgb(), color.alpha()));
        }

        float pixel = GuiScales.guiPixel();

        for (int variable : ROUNDING_VARS) {
            ImGui.pushStyleVar(variable, 0.0F);
        }

        for (int variable : BORDER_VARS) {
            ImGui.pushStyleVar(variable, pixel);
        }

        ImGui.pushStyleVar(ImGuiStyleVar.WindowPadding, 5.0F * pixel, 5.0F * pixel);
        ImGui.pushStyleVar(ImGuiStyleVar.FramePadding, 3.0F * pixel, 1.5F * pixel);
        ImGui.pushStyleVar(ImGuiStyleVar.ItemSpacing, 4.0F * pixel, 3.0F * pixel);
        ImGui.pushStyleVar(ImGuiStyleVar.ScrollbarSize, 6.0F * pixel);
    }

    private static void pushBase() {
        for (int i = 0; i < COLORS.length; i++) {
            ImVec4 color = BASE_COLORS[i];
            ImGui.pushStyleColor(COLORS[i].index(), color.x, color.y, color.z, color.w);
        }

        for (int i = 0; i < ROUNDING_VARS.length; i++) {
            ImGui.pushStyleVar(ROUNDING_VARS[i], BASE_ROUNDING[i]);
        }

        for (int i = 0; i < BORDER_VARS.length; i++) {
            ImGui.pushStyleVar(BORDER_VARS[i], BASE_BORDERS[i]);
        }

        ImGui.pushStyleVar(ImGuiStyleVar.WindowPadding, BASE_SPACING[0], BASE_SPACING[1]);
        ImGui.pushStyleVar(ImGuiStyleVar.FramePadding, BASE_SPACING[2], BASE_SPACING[3]);
        ImGui.pushStyleVar(ImGuiStyleVar.ItemSpacing, BASE_SPACING[4], BASE_SPACING[5]);
        ImGui.pushStyleVar(ImGuiStyleVar.ScrollbarSize, BASE_SPACING[6]);
    }
}
