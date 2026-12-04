package com.macuguita.mod_assembler.client.impl;

import java.nio.file.Path;
import java.util.Objects;

//? if <26.1
import com.macuguita.mod_assembler.client.impl.text.effect.TextEffectShaders;
import com.macuguita.mod_assembler.client.api.ImGuiHudEvents;
import com.macuguita.mod_assembler.client.api.ImGuiScreen;
import com.macuguita.mod_assembler.client.api.theme.ImGuiTheme;
import com.macuguita.mod_assembler.client.impl.font.ImGuiFontAtlas;
import com.macuguita.mod_assembler.client.impl.render.ImGuiRenderAtlas;
import com.macuguita.mod_assembler.client.impl.text.ImGuiTextCache;
import com.macuguita.mod_assembler.client.impl.theme.ImGuiThemeImpl;
import imgui.ImDrawData;
import imgui.ImGui;
import imgui.ImGuiIO;
import imgui.flag.ImGuiConfigFlags;
import imgui.gl3.ImGuiImplGl3;
import imgui.glfw.ImGuiImplGlfw;
import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.Nullable;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL30;
//? if >=1.21 {
import dev.yumi.mc.core.api.YumiMods;
//?} elif fabric {
/*import net.fabricmc.loader.api.FabricLoader;
*///?} else {
/*import net.minecraftforge.fml.loading.FMLPaths;
*///?}

//? if >=26.1
//import com.macuguita.mod_assembler.client.impl.render.PixelFiltering;
/**
 * Runs Dear ImGui on Minecraft's window and OpenGL context. Render thread only.
 */
@ApiStatus.Internal
public final class ImGuiBackend {
    // macOS needs this for Minecraft's OpenGL 3.2 core context
    private static final String GLSL_VERSION = "#version 150";
    private static final String INI_FILE = "mod_assembler_imgui.ini";
    private static final int HUD_CONFIG_FLAGS = ImGuiConfigFlags.NoMouse | ImGuiConfigFlags.NoMouseCursorChange;

    @Nullable
    private static ImGuiBackend backend;

    private final long window;
    private final ImGuiImplGlfw glfwBackend = new ImGuiImplGlfw();
    private final ImGuiImplGl3 glBackend = new ImGuiImplGl3();
    private final double[] cursorX = new double[1];
    private final double[] cursorY = new double[1];
    private boolean capturingInput;
    private boolean inFrame;

    private ImGuiBackend(long window) {
        this.window = window;

        ImGui.createContext();
        ImGui.getIO().setIniFilename(configDirectory().resolve(INI_FILE).toAbsolutePath().toString());

        if (!glfwBackend.init(window, false)) {
            throw new IllegalStateException("Failed to initialize the ImGui GLFW backend");
        }

        if (!glBackend.init(GLSL_VERSION)) {
            throw new IllegalStateException("Failed to initialize the ImGui OpenGL backend");
        }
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

    // Called right before the buffers are swapped
    public static void renderFrame() {
        Minecraft mc = Minecraft.getInstance();

        // The overlay covers resource reloads
        if (mc.getOverlay() != null) {
            ImGuiFontAtlas.markReloaded();
            //? if <26.1
            TextEffectShaders.clear();
        }

        // Callbacks must not change during GLFW event polling, or a running one gets freed
        if (mc.screen instanceof ImGuiScreen screen) {
            ImGuiBackend current = getOrCreate(mc);
            current.captureInput();
            current.renderScreen(screen);
            return;
        }

        if (backend != null) backend.releaseInput();

        if (isHudVisible(mc)) {
            getOrCreate(mc).renderHud(partialTick(mc));
        } else {
            // Whatever is shown instead may change the fonts
            ImGuiTextCache.clear();
        }
    }

    private static ImGuiBackend getOrCreate(Minecraft mc) {
        if (backend == null) {
            //? if >=26.1 {
            /*long window = mc.getWindow().handle();
            *///?} else {
            long window = mc.getWindow().getWindow();
            //?}
            backend = new ImGuiBackend(window);
        }

        return backend;
    }

    private static boolean isHudVisible(Minecraft mc) {
        return mc.level != null && mc.screen == null && mc.getOverlay() == null && !mc.options.hideGui;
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
        return backend != null && backend.capturingInput && ImGui.getIO().getWantTextInput();
    }

    public static void requireFrame() {
        if (backend == null || !backend.inFrame) {
            throw new IllegalStateException("Only possible while Mod Assembler is building an ImGui frame, "
                    + "in ImGuiScreen#renderImGui or ImGuiHudEvents.RENDER");
        }
    }

    private void captureInput() {
        if (capturingInput) return;

        glfwBackend.installCallbacks(window);
        ImGuiTypedText.install(window);

        // Drop stale input state from before the callbacks were installed
        ImGuiIO io = ImGui.getIO();
        io.clearEventsQueue();
        io.clearInputKeys();
        io.clearInputMouse();
        GLFW.glfwGetCursorPos(window, cursorX, cursorY);
        io.addMousePosEvent((float) cursorX[0], (float) cursorY[0]);
        capturingInput = true;
    }

    private void releaseInput() {
        if (!capturingInput) return;

        ImGuiTypedText.uninstall(window);
        glfwBackend.restoreCallbacks(window);
        // Reset ImGui's cursor shape
        GLFW.glfwSetCursor(window, 0L);
        capturingInput = false;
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
        glBackend.newFrame();
        glfwBackend.newFrame();
        ImGuiFontAtlas.update(glBackend);
        ImGui.newFrame();
        ImGuiRenderAtlas.beginFrame();
        ImGuiTextCache.beginFrame();
        //? if >=26.1
        //PixelFiltering.clear();
        inFrame = true;
        ImGuiThemeImpl.captureBaseStyle();
    }

    private void endFrame() {
        ImGuiTypedText.clear();
        ImGui.render();
        inFrame = false;
        ImDrawData drawData = ImGui.getDrawData();

        if (drawData.getCmdListsCount() == 0) return;

        // The draw data refers to slots that Minecraft has yet to fill
        ImGuiRenderAtlas.endFrame();

        // The GL backend restores its own state, but not the framebuffer
        int previousFramebuffer = GL30.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, 0);
        //? if >=26.1
        //PixelFiltering.apply();
        glBackend.renderDrawData(drawData);
        //? if >=26.1
        //PixelFiltering.restore();
        GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, previousFramebuffer);
    }
}
