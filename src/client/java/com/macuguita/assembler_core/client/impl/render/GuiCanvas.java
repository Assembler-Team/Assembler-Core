package com.macuguita.assembler_core.client.impl.render;

import java.util.Optional;

import com.macuguita.assembler_core.client.api.render.ImGuiCanvas;
import com.macuguita.assembler_core.client.api.render.ImGuiTexture;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.Nullable;
//? if >=26.1 {
/*import java.util.List;
import java.util.Objects;

import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.render.pip.GuiBannerResultRenderer;
import net.minecraft.client.gui.render.pip.GuiBookModelRenderer;
import net.minecraft.client.gui.render.pip.GuiEntityRenderer;
import net.minecraft.client.gui.render.pip.GuiSkinRenderer;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
*///?} else {
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.VertexSorting;
import org.joml.Matrix4f;
//?}
//? if <26.4 {
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
//?}
//? if >=26.1 <26.4 {
/*import com.mojang.blaze3d.opengl.GlTexture;
import net.minecraft.client.gui.render.pip.GuiSignRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.fog.FogRenderer;
*///?}
//? if neoforge && >=26.1 <26.4
//import net.minecraft.client.renderer.state.gui.pip.GuiSignRenderState;
//? if neoforge && >=26.1 {
/*import net.minecraft.client.renderer.state.gui.pip.GuiBannerResultRenderState;
import net.minecraft.client.renderer.state.gui.pip.GuiBookModelRenderState;
import net.minecraft.client.renderer.state.gui.pip.GuiEntityRenderState;
import net.minecraft.client.renderer.state.gui.pip.GuiSkinRenderState;
import net.neoforged.neoforge.client.ClientHooks;
import net.neoforged.neoforge.client.gui.PictureInPictureRendererRegistration;
*///?}

/**
 * Lets Minecraft draw a GUI into a texture of the window's size, so that what is drawn behaves as it would on a screen,
 * including its scissoring, and copies the part that was asked for into the render atlas. Render thread only.
 */
@ApiStatus.Internal
public final class GuiCanvas {
    @Nullable
    private static RenderTarget target;

    //? if >=26.1 {
    /*// Far outside any GUI, so that nothing takes the mouse to be over it
    private static final int NO_MOUSE = -10000;

    @Nullable
    private static GuiRenderState state;
    @Nullable
    private static GuiRenderer renderer;
    //? if <26.4 {
    @Nullable
    private static FogRenderer fog;
    private static int readFramebuffer;
    private static int drawFramebuffer;
    //?}
    // Set while this class's renderer draws, for the mixin that points it at the texture
    @Nullable
    private static RenderTarget drawingInto;
    *///?} else {
    private static final float NEAR = 1000.0F;
    private static final float FAR = 21000.0F;
    private static final float CAMERA_DISTANCE = 11000.0F;
    private static final int[] PREVIOUS_VIEWPORT = new int[4];
    private static final int[] PREVIOUS_SCISSOR = new int[4];
    //?}

    private GuiCanvas() {}

    // The area is in pixels of the window
    public static Optional<ImGuiTexture> paint(int width, int height, ImGuiCanvas.Painter painter) {
        Window window = Minecraft.getInstance().getWindow();
        int areaWidth = Math.min(width, window.getWidth());
        int areaHeight = Math.min(height, window.getHeight());

        if (areaWidth <= 0 || areaHeight <= 0) return Optional.empty();

        double guiScale = window.getGuiScale();

        return RenderAtlas.copyNow(areaWidth, areaHeight, (atlas, x, bottom, slotWidth, slotHeight) -> {
            RenderTarget canvas = target(window.getWidth(), window.getHeight());
            render(canvas, painter, Mth.ceil(slotWidth / guiScale), Mth.ceil(slotHeight / guiScale));
            // Textures start at the bottom, and the area is at the top of the canvas
            copy(canvas, atlas, canvas.height - slotHeight, x, bottom, slotWidth, slotHeight);
        });
    }

    public static void close() {
        if (target != null) {
            target.destroyBuffers();
            target = null;
        }

        //? if >=26.1 {
        /*if (renderer != null) {
            renderer.close();
            renderer = null;
        }

        state = null;
        drawingInto = null;
        //? if <26.4 {
        if (fog != null) {
            fog.close();
            fog = null;
        }

        if (readFramebuffer != 0) {
            GL30.glDeleteFramebuffers(readFramebuffer);
            readFramebuffer = 0;
        }

        if (drawFramebuffer != 0) {
            GL30.glDeleteFramebuffers(drawFramebuffer);
            drawFramebuffer = 0;
        }
        //?}
        *///?}
    }

    private static RenderTarget target(int width, int height) {
        if (target != null && (target.width != width || target.height != height)) {
            target.destroyBuffers();
            target = null;
        }

        if (target == null) target = RenderTargets.createTextureTarget("Assembler Core ImGui canvas", width, height);

        return target;
    }

    //? if >=26.1 {
    /*public static Optional<RenderTarget> targetOf(GuiRenderer drawing) {
        return drawing == renderer ? Optional.ofNullable(drawingInto) : Optional.empty();
    }

    private static void render(RenderTarget canvas, ImGuiCanvas.Painter painter, int width, int height) {
        Minecraft mc = Minecraft.getInstance();

        if (state == null) state = new GuiRenderState();

        if (renderer == null) renderer = createRenderer(mc, state);

        RenderTargets.clearColorAndDepth(canvas);
        RenderSystem.backupProjectionMatrix();
        drawingInto = canvas;
        boolean rendered = false;

        try {
            painter.paint(new GuiGraphics(mc, state, NO_MOUSE, NO_MOUSE), width, height);
            //? if >=26.4 {
            /^renderer.render();
            ^///?} else {
            if (fog == null) fog = new FogRenderer();

            renderer.render(fog.getBuffer(FogRenderer.FogMode.NONE));
            //?}
            rendered = true;
        } finally {
            if (rendered) {
                try {
                    renderer.endFrame();
                } finally {
                    state.reset();
                    drawingInto = null;
                    RenderSystem.restoreProjectionMatrix();
                }
            } else {
                // Whatever a painter that failed left behind must not show up next time
                state.reset();
                drawingInto = null;
                RenderSystem.restoreProjectionMatrix();
            }
        }
    }

    private static GuiRenderer createRenderer(Minecraft mc, GuiRenderState state) {
        FeatureRenderDispatcher features = mc.gameRenderer.getFeatureRenderDispatcher();
        //? if <26.4
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();

        //? if neoforge && >=26.4 {
        /^return new GuiRenderer(state, features,
                // NeoForge adds those of other mods to these
                ClientHooks.gatherPictureInPictureRenderers(List.of(
                        new PictureInPictureRendererRegistration<>(GuiEntityRenderState.class,
                                () -> new GuiEntityRenderer(mc.getEntityRenderDispatcher())),
                        new PictureInPictureRendererRegistration<>(GuiSkinRenderState.class, GuiSkinRenderer::new),
                        new PictureInPictureRendererRegistration<>(GuiBookModelRenderState.class,
                                GuiBookModelRenderer::new),
                        new PictureInPictureRendererRegistration<>(GuiBannerResultRenderState.class,
                                () -> new GuiBannerResultRenderer(mc.getAtlasManager())))));
        ^///?} elif >=26.4 {
        /^return new GuiRenderer(state, features, List.of(
                new GuiEntityRenderer(mc.getEntityRenderDispatcher()),
                new GuiSkinRenderer(),
                new GuiBookModelRenderer(),
                new GuiBannerResultRenderer(mc.getAtlasManager())));
        ^///?} elif neoforge {
        /^return new GuiRenderer(state, buffers, features.getSubmitNodeStorage(), features,
                // NeoForge adds those of other mods to these
                ClientHooks.gatherPictureInPictureRenderers(List.of(
                        new PictureInPictureRendererRegistration<>(GuiEntityRenderState.class,
                                source -> new GuiEntityRenderer(source, mc.getEntityRenderDispatcher())),
                        new PictureInPictureRendererRegistration<>(GuiSkinRenderState.class, GuiSkinRenderer::new),
                        new PictureInPictureRendererRegistration<>(GuiBookModelRenderState.class,
                                GuiBookModelRenderer::new),
                        new PictureInPictureRendererRegistration<>(GuiBannerResultRenderState.class,
                                source -> new GuiBannerResultRenderer(source, mc.getAtlasManager())),
                        new PictureInPictureRendererRegistration<>(GuiSignRenderState.class,
                                source -> new GuiSignRenderer(source, mc.getAtlasManager())))));
        ^///?} else {
        return new GuiRenderer(state, buffers, features.getSubmitNodeStorage(), features, List.of(
                new GuiEntityRenderer(buffers, mc.getEntityRenderDispatcher()),
                new GuiSkinRenderer(buffers),
                new GuiBookModelRenderer(buffers),
                new GuiBannerResultRenderer(buffers, mc.getAtlasManager()),
                new GuiSignRenderer(buffers, mc.getAtlasManager())));
        //?}
    }

    //? if >=26.4 {
    /^private static void copy(RenderTarget from, RenderTarget to, int fromBottom, int x, int bottom, int width,
            int height) {
        RenderSystem.getDevice().createCommandEncoder()
                .copyTextureToTexture(Objects.requireNonNull(from.getColorTexture(), "source color texture"),
                        Objects.requireNonNull(to.getColorTexture(), "target color texture"),
                        0, x, bottom, 0, fromBottom, width, height);
    }
    ^///?} else {
    // Minecraft's own copy between textures takes the size for the far corner here, which is only right at 0, 0
    private static void copy(RenderTarget from, RenderTarget to, int fromBottom, int x, int bottom, int width,
            int height) {
        if (readFramebuffer == 0) {
            readFramebuffer = GL30.glGenFramebuffers();
            drawFramebuffer = GL30.glGenFramebuffers();
        }

        int previousRead = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        int previousDraw = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        boolean scissorTest = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);

        try {
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, readFramebuffer);
            attach(GL30.GL_READ_FRAMEBUFFER,
                    ((GlTexture) Objects.requireNonNull(from.getColorTexture(), "source color texture")).glId());
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, drawFramebuffer);
            attach(GL30.GL_DRAW_FRAMEBUFFER,
                    ((GlTexture) Objects.requireNonNull(to.getColorTexture(), "target color texture")).glId());
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
            GL30.glBlitFramebuffer(0, fromBottom, width, fromBottom + height, x, bottom, x + width, bottom + height,
                    GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
            attach(GL30.GL_READ_FRAMEBUFFER, 0);
            attach(GL30.GL_DRAW_FRAMEBUFFER, 0);
        } finally {
            if (scissorTest) GL11.glEnable(GL11.GL_SCISSOR_TEST);

            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, previousRead);
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, previousDraw);
        }
    }

    private static void attach(int framebuffer, int texture) {
        GL30.glFramebufferTexture2D(framebuffer, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, texture, 0);
    }
    //?}
    *///?} else {
    private static void render(RenderTarget canvas, ImGuiCanvas.Painter painter, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        Window window = mc.getWindow();
        // Read first, as clearing the canvas already rebinds
        int previousRead = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        int previousDraw = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        boolean previousScissor = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
        GL11.glGetIntegerv(GL11.GL_VIEWPORT, PREVIOUS_VIEWPORT);

        if (previousScissor) GL11.glGetIntegerv(GL11.GL_SCISSOR_BOX, PREVIOUS_SCISSOR);

        boolean backedUpProjection = false;
        boolean pushedModelView = false;

        try {
            canvas.clear(Minecraft.ON_OSX);
            canvas.bindWrite(true);

            // Set up like Minecraft's GUI pass
            RenderSystem.backupProjectionMatrix();
            backedUpProjection = true;
            RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0.0F,
                    (float) (window.getWidth() / window.getGuiScale()),
                    (float) (window.getHeight() / window.getGuiScale()), 0.0F, NEAR, FAR),
                    VertexSorting.ORTHOGRAPHIC_Z);
            RenderTargets.pushGuiModelView(CAMERA_DISTANCE);
            pushedModelView = true;
            Lighting.setupFor3DItems();

            GuiGraphics graphics = new GuiGraphics(mc, mc.renderBuffers().bufferSource());
            painter.paint(graphics, width, height);
            graphics.flush();
        } finally {
            if (previousScissor) {
                RenderSystem.enableScissor(PREVIOUS_SCISSOR[0], PREVIOUS_SCISSOR[1], PREVIOUS_SCISSOR[2],
                        PREVIOUS_SCISSOR[3]);
            } else {
                // In case the painter did not end its own
                RenderSystem.disableScissor();
            }

            if (pushedModelView) RenderTargets.popGuiModelView();

            if (backedUpProjection) RenderSystem.restoreProjectionMatrix();

            GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, previousRead);
            GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, previousDraw);
            GlStateManager._viewport(PREVIOUS_VIEWPORT[0], PREVIOUS_VIEWPORT[1], PREVIOUS_VIEWPORT[2],
                    PREVIOUS_VIEWPORT[3]);
        }
    }

    private static void copy(RenderTarget from, RenderTarget to, int fromBottom, int x, int bottom, int width,
            int height) {
        int previousRead = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        int previousDraw = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        boolean scissorTest = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);

        try {
            GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, from.frameBufferId);
            GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, to.frameBufferId);

            if (scissorTest) GL11.glDisable(GL11.GL_SCISSOR_TEST);

            GL30.glBlitFramebuffer(0, fromBottom, width, fromBottom + height, x, bottom, x + width, bottom + height,
                    GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
        } finally {
            if (scissorTest) GL11.glEnable(GL11.GL_SCISSOR_TEST);

            GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, previousRead);
            GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, previousDraw);
        }
    }
    //?}
}
