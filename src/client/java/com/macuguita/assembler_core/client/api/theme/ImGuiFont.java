package com.macuguita.assembler_core.client.api.theme;

import java.util.Objects;

import com.macuguita.assembler_core.client.api.ImGuiHudEvents;
import com.macuguita.assembler_core.client.api.ImGuiScreen;
import com.macuguita.assembler_core.client.api.render.ImGuiText;
import com.macuguita.assembler_core.client.impl.font.ImGuiFontAtlas;
import com.macuguita.assembler_core.client.impl.font.ImGuiFontImpl;
import com.macuguita.assembler_core.client.impl.font.MinecraftImGuiFont;
import com.macuguita.imgui.ImFont;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Contract;

/**
 * A font for Dear ImGui's own widgets, such as labels, buttons and text fields: a TrueType font from the game's
 * resources, or {@linkplain #minecraft() Minecraft's}. For text drawn by Minecraft, with any of its fonts, use
 * {@link ImGuiText}.
 *
 * <p>Dear ImGui's default font, the one in use when none is pushed, is Noto Sans at size 16. It shows Hebrew, which Dear
 * ImGui lays out from left to right like any other script, and Japanese kana in every language, and Chinese ideographs, kanji (in their Simplified Chinese forms) and Hangul when the game's language
 * uses them; in other languages only those that appear in the translations. Fonts made here, and Minecraft's, take all
 * of these from the {@linkplain #addFallback fallback fonts} only.
 *
 * <p>A font file is any resource, such as {@code assets/<namespace>/font/<name>.ttf}, so resource packs can replace
 * it. Every character the file contains is loaded, up to {@code U+FFFF}; Dear ImGui cannot show those beyond, such as
 * most emoji, and does not shape scripts such as Arabic or Devanagari. Characters a font lacks are taken from the
 * {@linkplain #addFallback fallback fonts}.
 *
 * <p>Usage, inside {@link ImGuiScreen#renderImGui()} or {@link ImGuiHudEvents#RENDER}:
 * <pre>
 * 1. once, during client initialization, if wanted:
 *    ImGuiFont.addFallback(yourmod:font/cyrillic.ttf, new short[] {0x0400, 0x052F, 0})
 * 2. keep the font in a constant: ImGuiFont TITLE = ImGuiFont.of(yourmod:font/title.ttf, 20)
 * 3. every frame: TITLE.push(), submit widgets, ImGui.popFont()
 * </pre>
 *
 * <p>All fonts share one texture, which is rebuilt when a font is first used, so a new font appears one frame late.
 * Every size of every font is a copy of its characters in that texture: stick to a few sizes, and mind that fonts with
 * thousands of characters, as for Chinese, take tens of megabytes of video memory per size, which a fallback limited to
 * the common ones avoids. A file that is missing or not a TrueType font is reported in the log, and the font in use stays
 * in its place.
 */
@ApiStatus.NonExtendable
public interface ImGuiFont {
    /**
     * Refers to a font at a size. Equal arguments refer to the same loaded font.
     *
     * @param file the font file
     * @param size the height of a line in ImGui coordinates; the default font is 16
     * @return the font
     * @throws IllegalArgumentException if the size is not positive
     */
    @Contract(value = "_, _ -> new", pure = true)
    static ImGuiFont of(ResourceLocation file, float size) {
        Objects.requireNonNull(file, "file");

        return ImGuiFontImpl.create(file, size);
    }

    /**
     * Minecraft's default font, for ImGui's widgets and text fields to look like Minecraft's own, as the resource
     * packs in use draw it. It always has the size of Minecraft's text at the current GUI scale, and no shadow.
     *
     * <p>It covers the characters Minecraft keeps as pictures: Latin, Greek, Cyrillic and a number of symbols, up to
     * {@code U+FFFF}. Others, such as Chinese or Japanese, come from the {@linkplain #addFallback fallback fonts}, if
     * any holds them, and look as those do.
     *
     * @return the font
     */
    @Contract(pure = true)
    static ImGuiFont minecraft() {
        return MinecraftImGuiFont.INSTANCE;
    }

    /**
     * Adds a font that supplies the characters others lack, to Dear ImGui's default font as well as to every
     * {@code ImGuiFont}. Fallbacks are asked in the order they were added, and apply to all interfaces drawn through
     * Assembler Core. Adding the same file again does nothing.
     *
     * @param file the font file
     */
    static void addFallback(ResourceLocation file) {
        Objects.requireNonNull(file, "file");

        ImGuiFontAtlas.addFallback(file);
    }

    /**
     * Like {@link #addFallback(ResourceLocation)}, but takes only some characters of the file, which saves video memory
     * and time with large fonts. Inside an ImGui frame, Dear ImGui's own range helpers such as
     * {@code ImGui.getIO().getFonts().getGlyphRangesChineseSimplifiedCommon()} or {@code getGlyphRangesJapanese()} can
     * supply those ranges; before any ImGui frame has run, pass explicit Unicode pairs instead. Characters left out are
     * not shown unless another font supplies them.
     *
     * <p>A file is added once: the characters asked for first stay.
     *
     * @param file        the font file
     * @param glyphRanges pairs of first and last character, optionally ended by zero; copied
     * @throws IllegalArgumentException if the ranges are empty, unpaired or the wrong way round
     */
    static void addFallback(ResourceLocation file, short[] glyphRanges) {
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(glyphRanges, "glyphRanges");

        ImGuiFontAtlas.addFallback(file, glyphRanges);
    }

    /**
     * Marks this font as wanted so it is included the next time Dear ImGui's font atlas is built.
     *
     * <p>Safe to call outside an ImGui frame, for example during client initialization, so the font is built together
     * with the default font on startup instead of causing an extra atlas rebuild and a one-frame fallback when a
     * screen first opens. Calling this more than once for the same font does nothing.
     *
     * @throws IllegalStateException if too many different fonts are in use
     */
    void preload();

    /**
     * Makes this the font of the widgets that follow, until {@code ImGui.popFont()}.
     *
     * @throws IllegalStateException if called outside an ImGui frame, or too many different fonts are in use
     */
    void push();

    /**
     * {@return the Dear ImGui font, to draw with on a draw list. Valid for the current frame only; until the font is
     * loaded, the current font instead}
     *
     * @throws IllegalStateException if called outside an ImGui frame, or too many different fonts are in use
     */
    ImFont imFont();

    /**
     * {@return the size of this font in ImGui coordinates: the one it was asked for, or for Minecraft's font the one
     * that follows from the GUI scale}
     *
     * @throws IllegalStateException if called outside an ImGui frame on {@link #minecraft()}
     */
    @Contract(pure = true)
    float size();
}
