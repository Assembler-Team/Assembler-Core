package com.macuguita.assembler_core.testmod.screen;

import java.util.List;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;

import com.macuguita.assembler_core.api.text.TextEffects;
import com.macuguita.assembler_core.client.api.ImGuiScaling;
import com.macuguita.assembler_core.client.api.ImGuiScreen;
import com.macuguita.assembler_core.client.api.widget.ImGuiButton;
import com.macuguita.assembler_core.client.api.widget.ImGuiIcon;
import com.macuguita.assembler_core.client.api.widget.ImGuiPanel;
import com.macuguita.assembler_core.client.api.widget.ImGuiWidgets;
import com.macuguita.assembler_core.testmod.Screens;
import com.macuguita.assembler_core.testmod.editor.TextEditor;
import com.macuguita.imgui.ImGui;
import com.macuguita.imgui.flag.ImGuiCond;
import com.macuguita.imgui.flag.ImGuiWindowFlags;
import com.macuguita.imgui.type.ImString;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

/**
 * Making a widget of your own from Assembler Core's primitives, with {@link TextEditor}. Two of them: one with a small markup of its own, a toolbar and completion, as a game's dialog editor would have
 * them, and a bare one that looks like Dear ImGui.
 */
public final class TextEditorDemoScreen extends ImGuiScreen {
    private static final float MARGIN = 8.0F;
    private static final float WIDTH = 200.0F;
    private static final float HEIGHT = 80.0F;
    private static final float BUTTON = 16.0F;
    private static final int LIMIT = 400;
    private static final List<String> VARIABLES = List.of("player", "self", "selfName", "selfUuid");
    private static final Pattern VARIABLE_START = Pattern.compile("\\$\\{(\\w*)$");
    private static final Style MARKER = Style.EMPTY.withColor(ChatFormatting.DARK_GRAY);
    private static final List<Markup> MARKUPS = List.of(
            Markup.of("\\*\\*", Style.EMPTY.withBold(true)),
            Markup.of("(?<!\\*)\\*(?!\\*)", Style.EMPTY.withItalic(true)),
            Markup.of("__", Style.EMPTY.withUnderlined(true)),
            Markup.of("~~", Style.EMPTY.withStrikethrough(true)),
            Markup.of("\\|\\|", Style.EMPTY.withObfuscated(true)),
            Markup.of("==", Style.EMPTY.assembler_core$withTextEffects(TextEffects.WAVE,
                    TextEffects.RAINBOW)));
    private static final Pattern VARIABLE = Pattern.compile("\\$\\{\\w*}");

    private final Screen parent;
    private final TextEditor dialog = new TextEditor();
    private final TextEditor notes = new TextEditor();
    private final ImString otherInput = new ImString(64);
    private int changes;

    // A marker on both sides of a part of one line, and what it does to that part
    private record Markup(Pattern pattern, Style style) {
        static Markup of(String marker, Style style) {
            return new Markup(Pattern.compile("(" + marker + ")(?=\\S)(.+?)(?<=\\S)(" + marker + ")"), style);
        }
    }

    public TextEditorDemoScreen(Screen parent) {
        super(Component.translatable("screen.assembler_core_testmod.text_editor"));
        this.parent = parent;

        dialog.setText("Hello ${player}, **thanks** for your *work*!\n"
                + "__Underlined__, ~~gone~~, ==magic== and ||secret|| words wrap onto as many lines as they need.");
        dialog.setCharacterLimit(LIMIT);
        dialog.setFrame(TextEditor.Frame.TEXTURED);
        dialog.setPlaceholder(Component.literal("What should it say?"));
        dialog.setHighlighter(TextEditorDemoScreen::highlight);
        dialog.setCompleter(TextEditorDemoScreen::complete);
        dialog.setShortcut('b', () -> dialog.toggleWrap("**", "**"));
        dialog.setShortcut('i', () -> dialog.toggleWrap("*", "*"));
        dialog.setShortcut('u', () -> dialog.toggleWrap("__", "__"));
        notes.setPlaceholder(Component.literal("Plain notes..."));
    }

    private static void highlight(String text, TextEditor.Styles styles) {
        for (Markup markup : MARKUPS) {
            markup.pattern().matcher(text).results().forEach(match -> {
                styles.apply(match.start(2), match.end(2), markup.style());
                styles.apply(match.start(1), match.end(1), MARKER);
                styles.apply(match.start(3), match.end(3), MARKER);
            });
        }

        VARIABLE.matcher(text)
                .results()
                .forEach(match -> styles.apply(match.start(), match.end(),
                        Style.EMPTY.withColor(ChatFormatting.AQUA)));
    }

    private static List<TextEditor.Completion> complete(String text, int cursor) {
        return VARIABLE_START.matcher(text.substring(0, cursor))
                .results()
                .findFirst()
                .map(match -> offers(match, cursor))
                .orElseGet(List::of);
    }

    private static List<TextEditor.Completion> offers(MatchResult match, int cursor) {
        return VARIABLES.stream()
                .filter(name -> name.startsWith(match.group(1)))
                .map(name -> new TextEditor.Completion(Component.literal(name), match.start(1), cursor, name + "}"))
                .toList();
    }

    @Override
    public void renderImGui() {
        float unit = ImGuiScaling.guiPixel();
        dialogEditor(unit);
        plainEditor(unit);
    }

    @Override
    public void onClose() {
        Screens.open(parent);
    }

    private void dialogEditor(float unit) {
        ImGui.setNextWindowPos(MARGIN * unit, MARGIN * unit, ImGuiCond.Appearing);

        if (ImGuiPanel.LIGHT.begin("Dialog text", ImGuiWindowFlags.AlwaysAutoResize)) {
            ImGuiWidgets.title(Component.literal("DIALOG"));
            toolbar(unit);

            if (dialog.submit("dialog", WIDTH * unit, HEIGHT * unit)) changes++;

            ImGuiWidgets.label(Component.literal(dialog.text().length() + "/" + LIMIT + ", changed " + changes
                    + " times"));
            ImGuiWidgets.label(Component.literal("Type ${ for completion"));

            if (ImGuiButton.of(Component.translatable("gui.back")).withSize(WIDTH * unit, BUTTON * unit).submit()) {
                onClose();
            }
        }

        ImGuiPanel.LIGHT.end();
    }

    private void toolbar(float unit) {
        ImGui.beginDisabled(!dialog.canUndo());

        if (ImGuiWidgets.iconButton(ImGuiIcon.UNDO, Component.literal("Undo"))) {
            dialog.undo();
            dialog.focus();
        }

        ImGui.endDisabled();
        ImGui.sameLine();
        ImGui.beginDisabled(!dialog.canRedo());

        if (ImGuiWidgets.iconButton(ImGuiIcon.REDO, Component.literal("Redo"))) {
            dialog.redo();
            dialog.focus();
        }

        ImGui.endDisabled();
        wrapButton("B", "**", unit);
        wrapButton("I", "*", unit);
        wrapButton("U", "__", unit);
        wrapButton("S", "~~", unit);
        wrapButton("?", "||", unit);
        wrapButton("Wave", "==", unit);
    }

    private void wrapButton(String label, String marker, float unit) {
        ImGui.sameLine();
        float width = Math.max(BUTTON, 8.0F + 6.0F * label.length()) * unit;

        if (ImGuiButton.of(Component.literal(label)).withSize(width, BUTTON * unit).submit()) {
            // Without a selection, the word the cursor is in
            if (!dialog.hasSelection()) dialog.selectWord();

            dialog.toggleWrap(marker, marker);
            dialog.focus();
        }
    }

    private void plainEditor(float unit) {
        ImGui.setNextWindowPos((WIDTH + 5.0F * MARGIN) * unit, MARGIN * unit, ImGuiCond.Appearing);

        if (ImGui.begin("Notes", ImGuiWindowFlags.AlwaysAutoResize)) {
            notes.submit("notes", 140.0F * unit, 50.0F * unit);
            ImGui.inputText("Another input", otherInput);
            ImGui.text(notes.isFocused() ? "Focused" : "Not focused");
        }

        ImGui.end();
    }
}
