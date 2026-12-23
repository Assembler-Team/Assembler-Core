package com.macuguita.assembler_core.client.impl;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;

//? if >=26.1 {
/*import com.macuguita.assembler_core.client.impl.text.effect.TextEffectPipelines;
*///?} else {
import com.macuguita.assembler_core.client.impl.text.effect.TextEffectShaders;
//?}
import com.macuguita.assembler_core.client.api.ImGuiHudEvents;
import com.macuguita.assembler_core.client.api.ImGuiScreen;
import com.macuguita.assembler_core.client.api.ImGuiScreenEvents;
import com.macuguita.assembler_core.client.api.theme.ImGuiTheme;
import com.macuguita.assembler_core.client.impl.font.ImGuiFontAtlas;
import com.macuguita.assembler_core.client.impl.gpu.GpuBackend;
import com.macuguita.assembler_core.client.impl.input.InputBlocker;
import com.macuguita.assembler_core.client.impl.input.TypedText;
import com.macuguita.assembler_core.client.impl.render.GuiCanvas;
import com.macuguita.assembler_core.client.impl.render.RenderAtlas;
import com.macuguita.assembler_core.client.impl.text.TextCache;
import com.macuguita.assembler_core.client.impl.texture.SpriteMetadata;
import com.macuguita.assembler_core.client.impl.theme.DearImGuiTheme;
import com.macuguita.assembler_core.client.impl.theme.ThemeLook;
import com.macuguita.assembler_core.client.impl.widget.PanelWindows;
import com.macuguita.assembler_core.client.impl.window.WindowBackend;
import com.macuguita.assembler_core.impl.AssemblerCoreConstants;
import com.macuguita.imgui.ImDrawData;
import com.macuguita.imgui.ImGui;
import com.macuguita.imgui.ImGuiIO;
import com.macuguita.imgui.flag.ImGuiConfigFlags;
import com.macuguita.imgui.flag.ImGuiPopupFlags;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.Nullable;
//? if >=1.21 {
import dev.yumi.mc.core.api.YumiMods;
//?} elif fabric {
/*import net.fabricmc.loader.api.FabricLoader;
*///?} else {
/*import net.minecraftforge.fml.loading.FMLPaths;
*///?}

/**
 * Runs Dear ImGui in Minecraft: decides what is shown each frame and builds it. The window and the graphics card are
 * reached through {@link WindowBackend} and {@link GpuBackend}, which are all that differs between versions here.
 * Render thread only.
 */
@ApiStatus.Internal
public final class ImGuiBackend {
    private static final String INI_FILE = AssemblerCoreConstants.MOD_ID + "_imgui.ini";
    private static final int HUD_CONFIG_FLAGS = ImGuiConfigFlags.NoMouse | ImGuiConfigFlags.NoMouseCursorChange;

    @Nullable
    private static ImGuiBackend backend;

    private final WindowBackend window;
    private final GpuBackend gpu;
    private boolean inFrame;
    // Whether anything was drawn over a screen that is not Dear ImGui's in the last frame
    private boolean drewOverScreen;

    private ImGuiBackend() {
        ImGui.createContext();
        Path folder = gameDirectory().resolve(AssemblerCoreConstants.MOD_ID);

        try {
            Files.createDirectories(folder);
        } catch (IOException e) {
            LogUtils.getLogger().error("Could not create directory {}", folder, e);
        }

        ImGui.getIO().setIniFilename(folder.resolve(INI_FILE).toAbsolutePath().toString());
        window = WindowBackend.create();
        gpu = GpuBackend.get();
    }

    private static Path gameDirectory() {
        //? if >=1.21 {
        return YumiMods.get().getGameDirectory();
        //?} elif fabric {
        /*// Yumi's foundation library has no build for this version
        return FabricLoader.getInstance().getGameDir();
        *///?} else {
        /*// Yumi's foundation library has no build for this version
        return FMLPaths.GAMEDIR.get();
        *///?}
    }

    // Called once Minecraft has rendered its frame, right before it is shown
    public static void renderFrame() {
        Minecraft mc = Minecraft.getInstance();
        boolean reloading = mc.getOverlay() != null;

        // The overlay covers resource reloads
        if (reloading) {
            ImGuiFontAtlas.markReloaded();
            SpriteMetadata.clear();
            //? if <26.1
            TextEffectShaders.clear();
        }

        Optional<Screen> shown = currentScreen(mc);

        if (shown.isPresent() && !(shown.get() instanceof ImGuiScreen) && !reloading) {
            getOrCreate().renderOverScreen(shown.get(), partialTick(mc));
            return;
        }

        InputBlocker.setOverScreen(false);

        if (backend != null) backend.drewOverScreen = false;

        if (shown.isPresent() && shown.get() instanceof ImGuiScreen screen) {
            ImGuiBackend current = getOrCreate();
            current.window.captureInput();
            current.renderScreen(screen);
            return;
        }

        if (backend != null) backend.window.releaseInput();

        if (isHudVisible(mc, shown.isPresent(), reloading)) {
            getOrCreate().renderHud(partialTick(mc));
        } else {
            // Whatever is shown instead may change the fonts
            TextCache.clear();
        }
    }

    public static void shutdown() {
        GuiCanvas.close();
        RenderAtlas.close();
        TextCache.close();
        SpriteMetadata.clear();
        //? if >=26.1 {
        /*TextEffectPipelines.close();
        *///?} else {
        TextEffectShaders.close();
        //?}
        InputBlocker.setOverScreen(false);

        if (backend == null) return;

        ImGuiBackend current = backend;
        backend = null;
        current.inFrame = false;
        current.window.releaseInput();
        current.window.close();
        current.gpu.close();
        GpuBackend.reset();
        ImGui.destroyContext();
    }

    private static ImGuiBackend getOrCreate() {
        if (backend == null) backend = new ImGuiBackend();

        return backend;
    }

    private static Optional<Screen> currentScreen(Minecraft mc) {
        //? if >=26.4 {
        /*return Optional.ofNullable(mc.gui.screen());
        *///?} else {
        return Optional.ofNullable(mc.screen);
        //?}
    }

    private static boolean isHudVisible(Minecraft mc, boolean hasScreen, boolean reloading) {
        //? if >=26.4 {
        /*boolean hidden = mc.gui.hud.isHidden();
        *///?} else {
        boolean hidden = mc.options.hideGui;
        //?}

        return mc.level != null && !hasScreen && !reloading && !hidden;
    }

    public static float partialTick(Minecraft mc) {
        //? if >=1.21 {
        return mc.getTimer().getGameTimeDeltaPartialTick(true);
        //?} else {
        /*return mc.getFrameTime();
        *///?}
    }

    public static boolean isEditingText() {
        return backend != null && backend.window.isCapturingInput() && ImGui.getIO().getWantTextInput();
    }

    public static boolean shouldKeepOpenOnEsc() {
        if (isEditingText()) return true;

        return backend != null && backend.window.isCapturingInput()
                && ImGui.isPopupOpen("", ImGuiPopupFlags.AnyPopupId);
    }

    public static void requireFrame() {
        if (backend == null || !backend.inFrame) {
            throw new IllegalStateException("Only possible while Assembler Core is building an ImGui frame, "
                    + "in ImGuiScreen#renderImGui, ImGuiHudEvents.RENDER or ImGuiScreenEvents.RENDER");
        }
    }

    private void renderScreen(ImGuiScreen screen) {
        ImGui.getIO().removeConfigFlags(HUD_CONFIG_FLAGS);
        beginFrame();
        boolean completed = false;

        try {
            ImGuiTheme theme = Objects.requireNonNull(screen.theme(), "theme");
            theme.push();
            screen.renderImGui();
            theme.pop();
            completed = true;
        } finally {
            if (completed) {
                endFrame();
            } else {
                abortFrame();
            }
        }
    }

    // Input is only taken from the screen while there is something of Dear ImGui's on it, known a frame late
    private void renderOverScreen(Screen screen, float partialTick) {
        if (drewOverScreen) {
            window.captureInput();
        } else {
            window.releaseInput();
        }

        ImGuiIO io = ImGui.getIO();

        if (window.isCapturingInput()) {
            // The screen chooses the cursor, unless it is over something of Dear ImGui's
            boolean overImGui = io.getWantCaptureMouse();
            io.removeConfigFlags(HUD_CONFIG_FLAGS);

            if (!overImGui) io.addConfigFlags(ImGuiConfigFlags.NoMouseCursorChange);
        } else {
            io.addConfigFlags(HUD_CONFIG_FLAGS);
        }

        beginFrame();
        boolean completed = false;

        try {
            ImGuiScreenEvents.RENDER.invoker().onRenderImGuiOverScreen(screen, partialTick);
            completed = true;
        } finally {
            if (completed) {
                drewOverScreen = endFrame();
            } else {
                abortFrame();
            }
        }

        InputBlocker.setOverScreen(drewOverScreen && window.isCapturingInput());

        // The screen may change the fonts
        if (!drewOverScreen) TextCache.clear();
    }

    private void renderHud(float partialTick) {
        ImGui.getIO().addConfigFlags(HUD_CONFIG_FLAGS);
        beginFrame();
        boolean completed = false;

        try {
            ImGuiHudEvents.RENDER.invoker().onRenderImGuiHud(partialTick);
            completed = true;
        } finally {
            if (completed) {
                endFrame();
            } else {
                abortFrame();
            }
        }
    }

    private void beginFrame() {
        gpu.newFrame();
        window.newFrame();
        ImGuiFontAtlas.update(gpu);
        ImGui.newFrame();
        PanelWindows.resetFrame();
        ThemeLook.resetFrame();
        RenderAtlas.beginFrame();
        TextCache.beginFrame();
        inFrame = true;
        DearImGuiTheme.captureBaseStyle();
    }

    // Drops a frame whose building threw, skipping ImGui.render() so an unclosed window does not fire Dear ImGui's
    // assertion and terminate the JVM before the original exception is reported
    private void abortFrame() {
        TypedText.clear();
        inFrame = false;
    }

    // Whether there was anything to draw
    private boolean endFrame() {
        TypedText.clear();
        inFrame = false;
        ImGui.render();
        window.endFrame();
        ImDrawData drawData = ImGui.getDrawData();

        if (drawData.getCmdListsCount() == 0) return false;

        // The draw data refers to slots that Minecraft has yet to fill
        RenderAtlas.endFrame();
        gpu.render(drawData);

        return true;
    }
}
