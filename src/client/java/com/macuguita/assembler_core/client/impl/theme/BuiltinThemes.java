package com.macuguita.assembler_core.client.impl.theme;

import java.util.List;

import com.macuguita.assembler_core.client.api.theme.ImGuiTheme;
import com.macuguita.assembler_core.client.api.theme.ImGuiThemeBuilder;
import com.macuguita.assembler_core.client.api.widget.ImGuiButtonStyle;
import com.macuguita.assembler_core.client.api.widget.ImGuiPanel;
import com.macuguita.imgui.flag.ImGuiCol;
import com.macuguita.imgui.flag.ImGuiStyleVar;
import net.minecraft.sounds.SoundEvents;
import org.jetbrains.annotations.ApiStatus;

/**
 * The themes that come with the library, described with the same builder other mods use.
 */
@ApiStatus.Internal
public final class BuiltinThemes {
    private static final int BLACK = 0x000000;
    private static final int WHITE = 0xFFFFFF;
    private static final int DISABLED = 0xA0A0A0;
    private static final int HINT = 0xC6C6C6;
    private static final int DISABLED_ICON = 0x474747;
    private static final int DARK = 0x2E2E2E;
    private static final int MENU = 0x464646;
    private static final int BUTTON = 0x717171;
    private static final int BUTTON_HOVERED = 0x868686;
    private static final int BUTTON_ACTIVE = 0x5A5A5A;
    private static final int FIELD = 0x767676;
    private static final int FIELD_HOVERED = 0x828282;
    private static final int SCROLLBAR_GRAB = 0x5B5B5B;
    private static final int SCROLLBAR_GRAB_HOVERED = 0x4A4A4A;
    private static final int SCROLLBAR_GRAB_ACTIVE = 0x373737;
    private static final int GRAB = 0xC6C6C6;
    private static final int BLUE = 0x2962E6;
    private static final int LIGHT_BLUE = 0x53A0FF;

    // What the textured widgets use where no theme says otherwise
    static final ThemeLook DEFAULT_LOOK =
            ((CustomTheme) widgets(ImGuiTheme.builder(DearImGuiTheme.INSTANCE)).build()).look();

    public static final ImGuiTheme ASSEMBLER = assembler();

    private BuiltinThemes() {}

    // The colors of the textured widgets, which they have under any theme
    private static ImGuiThemeBuilder widgets(ImGuiThemeBuilder builder) {
        for (ImGuiButtonStyle style : List.of(ImGuiButtonStyle.NORMAL, ImGuiButtonStyle.PRIMARY,
                ImGuiButtonStyle.DANGER)) {
            builder.buttonText(style, WHITE, DISABLED);
        }

        builder.clickSound(SoundEvents.UI_BUTTON_CLICK.value());

        // These also color the pictures of icon buttons
        builder.buttonText(ImGuiButtonStyle.ICON, WHITE, DISABLED_ICON);

        // Dear ImGui's widgets are lighter on a light panel, so that its dark text stays readable on them
        return builder.textFieldText(WHITE, HINT)
                .dropdownText(0x3E3E3E, 0xA5A5A5)
                .panelColor(ImGuiPanel.LIGHT, ImGuiCol.FrameBg, 0xA8A8A8)
                .panelColor(ImGuiPanel.LIGHT, ImGuiCol.FrameBgHovered, 0xB4B4B4)
                .panelColor(ImGuiPanel.LIGHT, ImGuiCol.FrameBgActive, 0x989898)
                .panelColor(ImGuiPanel.LIGHT, ImGuiCol.Button, 0xA8A8A8)
                .panelColor(ImGuiPanel.LIGHT, ImGuiCol.ButtonHovered, 0xB4B4B4)
                .panelColor(ImGuiPanel.LIGHT, ImGuiCol.ButtonActive, 0x989898)
                .panelColor(ImGuiPanel.LIGHT, ImGuiCol.CheckMark, 0x1E1E1E)
                .panelColor(ImGuiPanel.LIGHT, ImGuiCol.SliderGrab, 0x5A5A5A)
                .panelColor(ImGuiPanel.LIGHT, ImGuiCol.SliderGrabActive, 0x3F3F3F);
    }

    private static ImGuiTheme assembler() {
        ImGuiThemeBuilder builder = ImGuiTheme.builder(RootTheme.INSTANCE)
                .color(ImGuiCol.Text, WHITE)
                .color(ImGuiCol.TextDisabled, DISABLED)
                .color(ImGuiCol.WindowBg, MENU)
                .color(ImGuiCol.ChildBg, BLACK, 0.0F)
                .color(ImGuiCol.PopupBg, MENU)
                .color(ImGuiCol.Border, BLACK)
                .color(ImGuiCol.BorderShadow, BLACK, 0.0F)
                .color(ImGuiCol.FrameBg, FIELD)
                .color(ImGuiCol.FrameBgHovered, FIELD_HOVERED)
                .color(ImGuiCol.FrameBgActive, BUTTON_ACTIVE)
                .color(ImGuiCol.TitleBg, DARK)
                .color(ImGuiCol.TitleBgActive, DARK)
                .color(ImGuiCol.TitleBgCollapsed, DARK, 0.8F)
                .color(ImGuiCol.MenuBarBg, DARK)
                .color(ImGuiCol.ScrollbarBg, BLACK, 0.0F)
                .color(ImGuiCol.ScrollbarGrab, SCROLLBAR_GRAB)
                .color(ImGuiCol.ScrollbarGrabHovered, SCROLLBAR_GRAB_HOVERED)
                .color(ImGuiCol.ScrollbarGrabActive, SCROLLBAR_GRAB_ACTIVE)
                .color(ImGuiCol.CheckMark, WHITE)
                .color(ImGuiCol.SliderGrab, GRAB)
                .color(ImGuiCol.SliderGrabActive, WHITE)
                .color(ImGuiCol.Button, BUTTON)
                .color(ImGuiCol.ButtonHovered, BUTTON_HOVERED)
                .color(ImGuiCol.ButtonActive, BUTTON_ACTIVE)
                .color(ImGuiCol.Header, BLUE, 0.6F)
                .color(ImGuiCol.HeaderHovered, BLUE, 0.8F)
                .color(ImGuiCol.HeaderActive, BLUE)
                .color(ImGuiCol.Separator, BLACK)
                .color(ImGuiCol.SeparatorHovered, LIGHT_BLUE, 0.8F)
                .color(ImGuiCol.SeparatorActive, LIGHT_BLUE)
                .color(ImGuiCol.ResizeGrip, BLUE, 0.4F)
                .color(ImGuiCol.ResizeGripHovered, BLUE, 0.8F)
                .color(ImGuiCol.ResizeGripActive, BLUE)
                .color(ImGuiCol.Tab, DARK)
                .color(ImGuiCol.TabHovered, BLUE)
                .color(ImGuiCol.TabActive, BUTTON)
                .color(ImGuiCol.TabUnfocused, DARK)
                .color(ImGuiCol.TabUnfocusedActive, BUTTON_ACTIVE)
                .color(ImGuiCol.PlotHistogram, BLUE)
                .color(ImGuiCol.TableHeaderBg, DARK)
                .color(ImGuiCol.TableBorderStrong, BLACK)
                .color(ImGuiCol.TableBorderLight, DARK)
                .color(ImGuiCol.TextSelectedBg, BLUE, 0.6F)
                .color(ImGuiCol.NavHighlight, LIGHT_BLUE)
                .color(ImGuiCol.ModalWindowDimBg, BLACK, 0.63F)
                .styleVar(ImGuiStyleVar.WindowRounding, 0.0F)
                .styleVar(ImGuiStyleVar.ChildRounding, 0.0F)
                .styleVar(ImGuiStyleVar.PopupRounding, 0.0F)
                .styleVar(ImGuiStyleVar.FrameRounding, 0.0F)
                .styleVar(ImGuiStyleVar.ScrollbarRounding, 0.0F)
                .styleVar(ImGuiStyleVar.GrabRounding, 0.0F)
                .styleVar(ImGuiStyleVar.TabRounding, 0.0F)
                .styleVar(ImGuiStyleVar.WindowBorderSize, 1.0F)
                .styleVar(ImGuiStyleVar.PopupBorderSize, 1.0F)
                .styleVar(ImGuiStyleVar.FrameBorderSize, 1.0F)
                .styleVar(ImGuiStyleVar.WindowPadding, 5.0F, 5.0F)
                .styleVar(ImGuiStyleVar.FramePadding, 3.0F, 1.5F)
                .styleVar(ImGuiStyleVar.ItemSpacing, 4.0F, 3.0F)
                // A line with a small handle, drawn by the library where it can (Scrollbars); elsewhere Dear ImGui's
                // own handle shows, with no track behind it
                .styleVar(ImGuiStyleVar.ScrollbarSize, 3.0F);

        // After the colors above, which would otherwise be those of the light panel too
        return widgets(builder).build();
    }
}
