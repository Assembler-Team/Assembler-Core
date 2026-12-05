package com.macuguita.mod_assembler.client.impl;

import java.nio.file.Path;
import java.util.Objects;

//? if <26.1
import com.macuguita.mod_assembler.client.impl.text.effect.TextEffectShaders;
import com.macuguita.mod_assembler.client.api.ImGuiHudEvents;
import com.macuguita.mod_assembler.client.api.ImGuiScreen;
import com.macuguita.mod_assembler.client.api.theme.ImGuiTheme;
import com.macuguita.mod_assembler.client.impl.font.ImGuiFontAtlas;
import com.macuguita.mod_assembler.client.impl.gpu.GpuBackend;
import com.macuguita.mod_assembler.client.impl.platform.WindowBackend;
import com.macuguita.mod_assembler.client.impl.render.ImGuiRenderAtlas;
import com.macuguita.mod_assembler.client.impl.text.ImGuiTextCache;
import com.macuguita.mod_assembler.client.impl.theme.ImGuiThemeImpl;
import imgui.ImDrawData;
import imgui.ImGui;
import imgui.flag.ImGuiConfigFlags;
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
    private static final String INI_FILE = "mod_assembler_imgui.ini";
    private static final int HUD_CONFIG_FLAGS = ImGuiConfigFlags.NoMouse | ImGuiConfigFlags.NoMouseCursorChange;

    @Nullable
    private static ImGuiBackend backend;

    private final WindowBackend window;
    private final GpuBackend gpu;
    private boolean inFrame;

    private ImGuiBackend() {
        ImGui.createContext();
        ImGui.getIO().setIniFilename(configDirectory().resolve(INI_FILE).toAbsolutePath().toString());
        window = WindowBackend.create();
        gpu = GpuBackend.get();
    }

    private static Path configDirectory() {
        //? if >=1.21 {
        return YumiMods.get().getConfigDirectory();
        //?} elif fabric {
        /*// Yumi's foundation library has no build for this version
        return FabricLoader.getInstance().getConfigDir();
        *///?} else {
        /*// Yumi's foundation library has no build for this version
        return FMLPaths.CONFIGDIR.get();
        *///?}
    }

    // Called once Minecraft has rendered its frame, right before it is shown
    public static void renderFrame() {
        Minecraft mc = Minecraft.getInstance();

        // The overlay covers resource reloads
        if (isReloading(mc)) {
            ImGuiFontAtlas.markReloaded();
            //? if <26.1
            TextEffectShaders.clear();
        }

        if (currentScreen(mc) instanceof ImGuiScreen screen) {
            ImGuiBackend current = getOrCreate();
            current.window.captureInput();
            current.renderScreen(screen);
            return;
        }

        if (backend != null) backend.window.releaseInput();

        if (isHudVisible(mc)) {
            getOrCreate().renderHud(partialTick(mc));
        } else {
            // Whatever is shown instead may change the fonts
            ImGuiTextCache.clear();
        }
    }

    private static ImGuiBackend getOrCreate() {
        if (backend == null) backend = new ImGuiBackend();

        return backend;
    }

    @Nullable
    private static Screen currentScreen(Minecraft mc) {
        //? if >=26.4 {
        /*return mc.gui.screen();
        *///?} else {
        return mc.screen;
        //?}
    }

    private static boolean isHudVisible(Minecraft mc) {
        //? if >=26.4 {
        /*boolean hidden = mc.gui.hud.isHidden();
        *///?} else {
        boolean hidden = mc.options.hideGui;
        //?}

        return mc.level != null && currentScreen(mc) == null && !isReloading(mc) && !hidden;
    }

    public static float partialTick(Minecraft mc) {
        //? if >=26.1 {
        /*return mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
        *///?} elif >=1.21 {
        return mc.getTimer().getGameTimeDeltaPartialTick(true);
        //?} else {
        /*return mc.getFrameTime();
        *///?}
    }

    public static boolean isEditingText() {
        return backend != null && backend.window.isCapturingInput() && ImGui.getIO().getWantTextInput();
    }

    public static void requireFrame() {
        if (backend == null || !backend.inFrame) {
            throw new IllegalStateException("Only possible while Mod Assembler is building an ImGui frame, "
                    + "in ImGuiScreen#renderImGui or ImGuiHudEvents.RENDER");
        }
    }

    private void renderScreen(ImGuiScreen screen) {
        ImGui.getIO().removeConfigFlags(HUD_CONFIG_FLAGS);
        beginFrame();
        ImGuiTheme theme = Objects.requireNonNull(screen.theme(), "theme");
        theme.push();
        screen.renderImGui();
        theme.pop();
        endFrame();
    }

    private void renderHud(float partialTick) {
        ImGui.getIO().addConfigFlags(HUD_CONFIG_FLAGS);
        beginFrame();
        ImGuiHudEvents.RENDER.invoker().onRenderImGuiHud(partialTick);
        endFrame();
    }

    private void beginFrame() {
        gpu.newFrame();
        window.newFrame();
        ImGuiFontAtlas.update(gpu);
        ImGui.newFrame();
        ImGuiRenderAtlas.beginFrame();
        ImGuiTextCache.beginFrame();
        inFrame = true;
        ImGuiThemeImpl.captureBaseStyle();
    }

    private void endFrame() {
        ImGuiTypedText.clear();
        ImGui.render();
        inFrame = false;
        window.endFrame();
        ImDrawData drawData = ImGui.getDrawData();

        if (drawData.getCmdListsCount() == 0) return;

        // The draw data refers to slots that Minecraft has yet to fill
        ImGuiRenderAtlas.endFrame();
        gpu.render(drawData);
    }

    private static boolean isReloading(Minecraft mc) {
        //? if >=26.4 {
        /*return mc.gui.overlay() != null;
        *///?} else {
        return mc.getOverlay() != null;
        //?}
    }
}
