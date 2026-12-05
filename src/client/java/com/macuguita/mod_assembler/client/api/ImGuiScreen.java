package com.macuguita.mod_assembler.client.api;

import com.macuguita.mod_assembler.client.api.theme.ImGuiTheme;
import com.macuguita.mod_assembler.client.api.widget.ImGuiWidgets;
import com.macuguita.mod_assembler.client.impl.ImGuiBackend;
import com.macuguita.mod_assembler.client.impl.ImGuiTypedText;

//? if <1.20.2
//import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * A Minecraft {@link Screen} whose interface is drawn with Dear ImGui.
 *
 * <p>While an instance is the current screen, {@link #renderImGui()} is called once per frame on the render thread,
 * inside an active ImGui frame, and ImGui receives mouse, keyboard and character input. Open it like any other screen.
 *
 * <p>Usage:
 * <pre>
 * 1. extend ImGuiScreen and pass a title to the constructor
 * 2. override renderImGui():
 *        if ImGui.begin("My window"):
 *            if ImGui.button("Close"): onClose()
 *        ImGui.end()
 * 3. open it with Minecraft's setScreen
 * </pre>
 *
 * <p>ImGui positions and sizes are in window coordinates, so they are not affected by Minecraft's GUI scale. ImGui is
 * drawn on top of everything Minecraft renders. Minecraft still receives the input too, as it does for any screen,
 * except that Escape does not close the screen while an ImGui text field is being edited. To draw over screens that are
 * not an instance of this class, see {@link ImGuiScreenEvents}.
 */
public abstract class ImGuiScreen extends Screen {
    /**
     * Creates a screen.
     *
     * @param title the title of the screen, used by Minecraft for narration
     */
    protected ImGuiScreen(Component title) {
        super(title);
    }

    /**
     * Submits the ImGui widgets of this screen for the current frame.
     *
     * <p>Called by Mod Assembler. Do not call {@code ImGui.newFrame()} or {@code ImGui.render()} from here, and do
     * not call this method outside an ImGui frame.
     */
    public abstract void renderImGui();

    /**
     * The look of Dear ImGui's widgets on this screen, applied around {@link #renderImGui()}. Asked every frame.
     *
     * @return {@linkplain ImGuiTheme#dearImGui() Dear ImGui's own look}, unless overridden
     */
    public ImGuiTheme theme() {
        return ImGuiTheme.dearImGui();
    }

    /**
     * The characters typed since the last frame, for widgets of your own that take text; Dear ImGui's inputs and
     * {@link ImGuiWidgets} do not need it. Keys such as the arrows are read with {@code ImGui.isKeyPressed}. While such
     * a widget has the keyboard, set {@code ImGui.getIO().setWantTextInput(true)} every frame, so that Escape does not
     * close the screen.
     *
     * @return the characters in the order they were typed, empty if there were none
     * @throws IllegalStateException if called outside an ImGui frame
     */
    public static String typedText() {
        return ImGuiTypedText.get();
    }

    //? if <1.20.2 {
    /*// Newer versions draw the background of every screen on their own. Without it, the previous screen stays visible.
    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
    }
    *///?}

    @Override
    public boolean shouldCloseOnEsc() {
        return !ImGuiBackend.isEditingText();
    }
}
