package com.macuguita.assembler_core.client.api.picker;

import java.util.Objects;

import com.macuguita.assembler_core.client.api.ImGuiScaling;
import com.macuguita.assembler_core.client.api.ImGuiScreen;
import com.macuguita.assembler_core.client.api.render.ImGuiText;
import com.macuguita.assembler_core.client.api.theme.ImGuiFont;
import com.macuguita.assembler_core.client.api.theme.ImGuiTheme;
import com.macuguita.assembler_core.client.api.widget.ImGuiButton;
import com.macuguita.assembler_core.client.api.widget.ImGuiPanel;
import com.macuguita.assembler_core.client.api.widget.ImGuiWidgets;
import com.macuguita.imgui.ImGui;
import com.macuguita.imgui.flag.ImGuiCol;
import com.macuguita.imgui.flag.ImGuiCond;
import com.macuguita.imgui.flag.ImGuiStyleVar;
import com.macuguita.imgui.flag.ImGuiWindowFlags;
import com.macuguita.imgui.type.ImString;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/**
 * A picker opened over another screen, drawn as NPC Assembler draws its pickers: a light panel in the middle of the
 * screen with a bold title, a search field, a list and a Cancel button, over the dimmed parent screen. Closing it goes
 * back to the parent.
 *
 * <p>The parent stays visible behind the picker when it is a {@link Backdrop}. Lengths named in pixels are Minecraft
 * GUI units.
 */
public abstract class ImGuiPickerScreen extends ImGuiScreen {
    /** The theme of the pickers when the parent is not an {@link ImGuiScreen}: the Assembler look in Minecraft's font. */
    public static final ImGuiTheme DEFAULT_THEME = ImGuiTheme.assembler().withFont(ImGuiFont.minecraft());

    /** The search fields' hint. */
    protected static final Component SEARCH = Component.translatable("assembler_core.picker.search");

    // Around the content and between rows, as NPC Assembler's pickers before its ImGui rewrite
    private static final float PADDING = 8.0F;
    private static final float SPACING = 4.0F;
    private static final float BUTTON_HEIGHT = 18.0F;
    private static final float CANCEL_WIDTH = 56.0F;
    private static final int VEIL = 0xA0000000;

    private static int lastVeilFrame = -10;

    /**
     * A screen that can draw itself, without taking input, behind a picker opened over it in the same ImGui frame.
     */
    public interface Backdrop {
        /**
         * Submits what the screen shows, as in {@link ImGuiScreen#renderImGui()}, without reacting to input.
         */
        void renderImGuiBackdrop();
    }

    /** The screen the picker goes back to. */
    protected final Screen parent;
    private @Nullable Runnable pending;

    /**
     * Creates a picker.
     *
     * @param title the title shown at the top of the panel
     * @param parent the screen to go back to
     */
    protected ImGuiPickerScreen(Component title, Screen parent) {
        super(title);
        this.parent = Objects.requireNonNull(parent, "parent");
    }

    /**
     * Submits the inside of the panel, after the title line.
     *
     * @param unit the size of a GUI pixel in ImGui coordinates
     */
    protected abstract void renderPanel(float unit);

    /**
     * @return the ImGui identifier of the panel window
     */
    protected abstract String windowId();

    /**
     * @return the width of the panel's content in GUI pixels
     */
    protected abstract float contentWidth();

    /**
     * @return what is written at the right of the title line, such as a count, or null for nothing
     */
    protected @Nullable Component titleNote() {
        return null;
    }

    @Override
    public ImGuiTheme theme() {
        return parent instanceof ImGuiScreen screen ? screen.theme() : DEFAULT_THEME;
    }

    @Override
    public boolean drawsBackground() {
        return !(parent instanceof Backdrop);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public final void renderImGui() {
        renderBackdrop(parent);

        float unit = ImGuiScaling.guiPixel();
        float width = contentWidth() * unit;
        ImGui.pushStyleVar(ImGuiStyleVar.WindowPadding, PADDING * unit, PADDING * unit);
        ImGui.pushStyleVar(ImGuiStyleVar.ItemSpacing, SPACING * unit, SPACING * unit);
        ImGui.setNextWindowPos(ImGui.getIO().getDisplaySizeX() / 2.0F, ImGui.getIO().getDisplaySizeY() / 2.0F,
                ImGuiCond.Always, 0.5F, 0.5F);

        if (ImGuiPanel.LIGHT.begin(windowId(), ImGuiWindowFlags.AlwaysAutoResize | ImGuiWindowFlags.NoMove)) {
            int text = textColor();
            ImGuiText.of(title.copy().withStyle(ChatFormatting.BOLD)).withColor(text).submit();
            Component note = titleNote();

            if (note != null) {
                ImGuiText noteText = ImGuiText.of(note).withColor(text);
                ImGui.sameLine(Math.max(0.0F, width - noteText.width()));
                noteText.submit();
            }

            renderPanel(unit);

            gap(unit, 2.0F);
            float cancelWidth = CANCEL_WIDTH * unit;
            ImGui.setCursorPosX(ImGui.getCursorPosX() + Math.max(0.0F, width - cancelWidth));

            if (ImGuiButton.of(Component.translatable("gui.cancel"))
                    .withSize(cancelWidth, BUTTON_HEIGHT * unit)
                    .submit()) {
                later(this::onClose);
            }
        }

        ImGuiPanel.LIGHT.end();
        ImGui.popStyleVar(2);

        if (pending != null) {
            Runnable action = pending;
            pending = null;
            action.run();
        }
    }

    /**
     * Runs an action once the frame's panel is submitted, such as closing the picker.
     *
     * @param action what to run
     */
    protected final void later(Runnable action) {
        this.pending = Objects.requireNonNull(action, "action");
    }

    /**
     * Closes the picker, then hands the pick to {@code onPick}.
     *
     * @param onPick what to do with the pick, run after the parent is back
     */
    protected final void pick(Runnable onPick) {
        later(() -> {
            onClose();
            onPick.run();
        });
    }

    /**
     * Submits a search field as wide as the content.
     *
     * @param id the ImGui identifier of the field
     * @param value the text searched for
     * @return whether the text changed
     */
    protected final boolean searchField(String id, ImString value) {
        ImGui.setNextItemWidth(contentWidth() * ImGuiScaling.guiPixel());

        return ImGuiWidgets.textField(id, SEARCH.getString(), value);
    }

    /**
     * Moves the cursor down by some GUI pixels, on top of the item spacing.
     *
     * @param unit the size of a GUI pixel in ImGui coordinates
     * @param pixels how far
     */
    protected static void gap(float unit, float pixels) {
        ImGui.setCursorPosY(ImGui.getCursorPosY() + pixels * unit);
    }

    /**
     * @return the color of text on the panel as {@code 0xRRGGBB}
     */
    protected static int textColor() {
        int packed = ImGui.getColorU32(ImGuiCol.Text);

        return (packed & 0xFF) << 16 | (packed & 0xFF00) | (packed >> 16 & 0xFF);
    }

    /**
     * Converts Minecraft's {@code 0xAARRGGBB} into Dear ImGui's packed {@code 0xAABBGGRR}.
     *
     * @param argb the color
     * @return the packed color
     */
    protected static int packed(int argb) {
        return (argb & 0xFF00FF00) | (argb >> 16 & 0xFF) | (argb & 0xFF) << 16;
    }

    /**
     * Draws the parent, when it is a {@link Backdrop}, then dims the whole screen for a picker or popup submitted
     * after it.
     *
     * @param parent the screen under the picker
     */
    public static void renderBackdrop(@Nullable Screen parent) {
        if (parent instanceof Backdrop backdrop) backdrop.renderImGuiBackdrop();

        // The veil is a window over the whole screen, submitted after the parent's windows, so that it dims them all
        float width = ImGui.getIO().getDisplaySizeX();
        float height = ImGui.getIO().getDisplaySizeY();
        ImGui.setNextWindowPos(0.0F, 0.0F);
        ImGui.setNextWindowSize(width, height);
        int frame = ImGui.getFrameCount();

        // The picker just opened: lift the veil over the parent's windows
        if (frame != lastVeilFrame + 1) ImGui.setNextWindowFocus();

        lastVeilFrame = frame;
        ImGui.pushStyleVar(ImGuiStyleVar.WindowPadding, 0.0F, 0.0F);
        ImGui.pushStyleVar(ImGuiStyleVar.WindowBorderSize, 0.0F);
        int flags = ImGuiWindowFlags.NoDecoration | ImGuiWindowFlags.NoInputs | ImGuiWindowFlags.NoNav
                | ImGuiWindowFlags.NoBackground | ImGuiWindowFlags.NoSavedSettings | ImGuiWindowFlags.NoMove;

        if (ImGui.begin("##assembler_picker_veil", flags)) {
            ImGui.getWindowDrawList().addRectFilled(0.0F, 0.0F, width, height, packed(VEIL));
        }

        ImGui.end();
        ImGui.popStyleVar(2);
    }

    @Override
    public void onClose() {
        if (minecraft != null) minecraft.setScreen(parent);
    }
}
