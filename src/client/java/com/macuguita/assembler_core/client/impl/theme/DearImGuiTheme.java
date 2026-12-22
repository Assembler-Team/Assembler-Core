package com.macuguita.assembler_core.client.impl.theme;

import java.util.Objects;

import com.macuguita.assembler_core.client.api.theme.ImGuiTheme;
import com.macuguita.assembler_core.client.impl.ImGuiBackend;
import com.macuguita.imgui.ImFont;
import com.macuguita.imgui.ImGui;
import com.macuguita.imgui.ImGuiStyle;
import com.macuguita.imgui.ImVec4;
import com.macuguita.imgui.flag.ImGuiCol;
import com.macuguita.imgui.flag.ImGuiStyleVar;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.Nullable;

/**
 * Dear ImGui's own look: the style and font it had before any theme, read at the start of every frame.
 */
@ApiStatus.Internal
public enum DearImGuiTheme implements ImGuiTheme {
    INSTANCE;

    private static final int[] FLOAT_VARS = {
            ImGuiStyleVar.Alpha,
            ImGuiStyleVar.DisabledAlpha,
            ImGuiStyleVar.WindowRounding,
            ImGuiStyleVar.WindowBorderSize,
            ImGuiStyleVar.ChildRounding,
            ImGuiStyleVar.ChildBorderSize,
            ImGuiStyleVar.PopupRounding,
            ImGuiStyleVar.PopupBorderSize,
            ImGuiStyleVar.FrameRounding,
            ImGuiStyleVar.FrameBorderSize,
            ImGuiStyleVar.IndentSpacing,
            ImGuiStyleVar.ScrollbarSize,
            ImGuiStyleVar.ScrollbarRounding,
            ImGuiStyleVar.GrabMinSize,
            ImGuiStyleVar.GrabRounding,
            ImGuiStyleVar.TabRounding,
            ImGuiStyleVar.TabBorderSize,
            ImGuiStyleVar.SeparatorTextBorderSize,
            ImGuiStyleVar.DockingSeparatorSize,
    };
    private static final int[] PAIR_VARS = {
            ImGuiStyleVar.WindowPadding,
            ImGuiStyleVar.WindowMinSize,
            ImGuiStyleVar.WindowTitleAlign,
            ImGuiStyleVar.FramePadding,
            ImGuiStyleVar.ItemSpacing,
            ImGuiStyleVar.ItemInnerSpacing,
            ImGuiStyleVar.CellPadding,
            ImGuiStyleVar.ButtonTextAlign,
            ImGuiStyleVar.SelectableTextAlign,
            ImGuiStyleVar.SeparatorTextAlign,
            ImGuiStyleVar.SeparatorTextPadding,
    };

    private static final ImVec4[] BASE_COLORS = new ImVec4[ImGuiCol.COUNT];
    private static final float[] BASE_FLOATS = new float[FLOAT_VARS.length];
    private static final float[] BASE_PAIRS = new float[PAIR_VARS.length * 2];

    // The font in use at the start of every frame, which is Dear ImGui's default one
    @Nullable
    private static ImFont baseFont;

    static {
        for (int i = 0; i < BASE_COLORS.length; i++) {
            BASE_COLORS[i] = new ImVec4();
        }
    }

    // Called at the start of a frame, while no theme is pushed
    public static void captureBaseStyle() {
        ImGuiStyle style = ImGui.getStyle();
        baseFont = ImGui.getFont();

        for (int i = 0; i < BASE_COLORS.length; i++) {
            style.getColor(i, BASE_COLORS[i]);
        }

        // In the order of FLOAT_VARS
        BASE_FLOATS[0] = style.getAlpha();
        BASE_FLOATS[1] = style.getDisabledAlpha();
        BASE_FLOATS[2] = style.getWindowRounding();
        BASE_FLOATS[3] = style.getWindowBorderSize();
        BASE_FLOATS[4] = style.getChildRounding();
        BASE_FLOATS[5] = style.getChildBorderSize();
        BASE_FLOATS[6] = style.getPopupRounding();
        BASE_FLOATS[7] = style.getPopupBorderSize();
        BASE_FLOATS[8] = style.getFrameRounding();
        BASE_FLOATS[9] = style.getFrameBorderSize();
        BASE_FLOATS[10] = style.getIndentSpacing();
        BASE_FLOATS[11] = style.getScrollbarSize();
        BASE_FLOATS[12] = style.getScrollbarRounding();
        BASE_FLOATS[13] = style.getGrabMinSize();
        BASE_FLOATS[14] = style.getGrabRounding();
        BASE_FLOATS[15] = style.getTabRounding();
        BASE_FLOATS[16] = style.getTabBorderSize();
        BASE_FLOATS[17] = style.getSeparatorTextBorderSize();
        BASE_FLOATS[18] = style.getDockingSeparatorSize();

        // In the order of PAIR_VARS
        BASE_PAIRS[0] = style.getWindowPaddingX();
        BASE_PAIRS[1] = style.getWindowPaddingY();
        BASE_PAIRS[2] = style.getWindowMinSizeX();
        BASE_PAIRS[3] = style.getWindowMinSizeY();
        BASE_PAIRS[4] = style.getWindowTitleAlignX();
        BASE_PAIRS[5] = style.getWindowTitleAlignY();
        BASE_PAIRS[6] = style.getFramePaddingX();
        BASE_PAIRS[7] = style.getFramePaddingY();
        BASE_PAIRS[8] = style.getItemSpacingX();
        BASE_PAIRS[9] = style.getItemSpacingY();
        BASE_PAIRS[10] = style.getItemInnerSpacingX();
        BASE_PAIRS[11] = style.getItemInnerSpacingY();
        BASE_PAIRS[12] = style.getCellPaddingX();
        BASE_PAIRS[13] = style.getCellPaddingY();
        BASE_PAIRS[14] = style.getButtonTextAlignX();
        BASE_PAIRS[15] = style.getButtonTextAlignY();
        BASE_PAIRS[16] = style.getSelectableTextAlignX();
        BASE_PAIRS[17] = style.getSelectableTextAlignY();
        BASE_PAIRS[18] = style.getSeparatorTextAlignX();
        BASE_PAIRS[19] = style.getSeparatorTextAlignY();
        BASE_PAIRS[20] = style.getSeparatorTextPaddingX();
        BASE_PAIRS[21] = style.getSeparatorTextPaddingY();
    }

    @Override
    public void push() {
        ImGuiBackend.requireFrame();

        for (int i = 0; i < BASE_COLORS.length; i++) {
            ImVec4 color = BASE_COLORS[i];
            ImGui.pushStyleColor(i, color.x, color.y, color.z, color.w);
        }

        for (int i = 0; i < FLOAT_VARS.length; i++) {
            ImGui.pushStyleVar(FLOAT_VARS[i], BASE_FLOATS[i]);
        }

        for (int i = 0; i < PAIR_VARS.length; i++) {
            ImGui.pushStyleVar(PAIR_VARS[i], BASE_PAIRS[2 * i], BASE_PAIRS[2 * i + 1]);
        }

        ImGui.pushFont(Objects.requireNonNull(baseFont, "base font"));
        // Nothing of a surrounding theme's sprites carries over
        ThemeLook.push(BuiltinThemes.DEFAULT_LOOK);
    }

    @Override
    public void pop() {
        ImGuiBackend.requireFrame();
        ThemeLook.pop();
        ImGui.popFont();
        ImGui.popStyleVar(FLOAT_VARS.length + PAIR_VARS.length);
        ImGui.popStyleColor(BASE_COLORS.length);
    }
}
