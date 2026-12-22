package com.macuguita.assembler_core.client.impl.theme;

import java.util.List;

import com.macuguita.assembler_core.client.api.theme.ImGuiTheme;
import com.macuguita.assembler_core.client.impl.GuiScales;
import com.macuguita.assembler_core.client.impl.ImGuiBackend;
import com.macuguita.assembler_core.client.impl.Tints;
import com.macuguita.imgui.ImGui;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.Nullable;

/**
 * A theme made with the builder: another theme with colors, style variables and sprites changed.
 */
@ApiStatus.Internal
public record CustomTheme(ImGuiTheme base, List<StyleColor> colors, List<StyleValue> values, ThemeLook look,
        @Nullable ThemeLook resolvedLook) implements ImGuiTheme {
    public record StyleColor(int index, int rgb, float alpha) {}

    /**
     * A style variable. {@code y} is only used by variables of two numbers, and lengths are in GUI units.
     */
    public record StyleValue(int variable, float x, float y, boolean pair, boolean length) {}

    public static CustomTheme of(ImGuiTheme base, List<StyleColor> colors, List<StyleValue> values, ThemeLook look) {
        ThemeLook resolved = ThemeLook.fixedLook(base).map(baseLook -> baseLook.with(look)).orElse(null);

        return new CustomTheme(base, colors, values, look, resolved);
    }

    @Override
    public void push() {
        base.push();

        for (StyleColor color : colors) {
            ImGui.pushStyleColor(color.index(), Tints.of(color.rgb(), color.alpha()));
        }

        float pixel = GuiScales.guiPixel();

        for (StyleValue value : values) {
            float scale = value.length() ? pixel : 1.0F;

            if (value.pair()) {
                ImGui.pushStyleVar(value.variable(), value.x() * scale, value.y() * scale);
            } else {
                ImGui.pushStyleVar(value.variable(), value.x() * scale);
            }
        }

        ThemeLook.push(resolvedLook != null ? resolvedLook : ThemeLook.current().with(look));
    }

    @Override
    public void pop() {
        ImGuiBackend.requireFrame();
        ThemeLook.pop();

        if (!values.isEmpty()) ImGui.popStyleVar(values.size());
        if (!colors.isEmpty()) ImGui.popStyleColor(colors.size());

        base.pop();
    }
}
