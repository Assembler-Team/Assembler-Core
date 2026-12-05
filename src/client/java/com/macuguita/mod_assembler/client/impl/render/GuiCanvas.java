package com.macuguita.mod_assembler.client.impl.render;

import java.util.Optional;

import com.macuguita.mod_assembler.client.api.render.ImGuiCanvas;
import com.macuguita.mod_assembler.client.api.render.ImGuiTexture;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.Nullable;
//? if >=26.1 {
/*import java.util.List;

import com.mojang.blaze3d.ProjectionType;
import net.minecraft.client.gui.GuiGraphicsExtractor;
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
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
//?}
//? if >=26.4 {
/*import com.mojang.renderpearl.api.GpuFormat;
import org.joml.Vector4f;
*///?} elif >=26.1 {
/*import com.mojang.blaze3d.opengl.GlTexture;
import net.minecraft.client.gui.render.pip.GuiSignRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
*///?}
//? if neoforge && >=26.1 {
/*import net.minecraft.client.renderer.state.gui.pip.GuiBannerResultRenderState;
import net.minecraft.client.renderer.state.gui.pip.GuiBookModelRenderState;
import net.minecraft.client.renderer.state.gui.pip.GuiEntityRenderState;
import net.minecraft.client.renderer.state.gui.pip.GuiSignRenderState;
import net.minecraft.client.renderer.state.gui.pip.GuiSkinRenderState;
import net.neoforged.neoforge.client.ClientHooks;
import net.neoforged.neoforge.client.gui.PictureInPictureRendererRegistration;
*///?}
//? if >=1.21 && <26.1 {
import org.joml.Matrix4fStack;
//?} elif <1.21 {
/*import com.mojang.blaze3d.vertex.PoseStack;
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
    /^@Nullable
    private static FogRenderer fog;
    private static int readFramebuffer;
    private static int drawFramebuffer;
    ^///?}
    // Set while this class's renderer draws, for the mixin that points it at the texture
    @Nullable
    private static RenderTarget drawingInto;
    *///?} else {
    private static final float NEAR = 1000.0F;
    private static final float FAR = 21000.0F;
    private static final float CAMERA_DISTANCE = 11000.0F;
    private static final int[] PREVIOUS_VIEWPORT = new int[4];
    //?}

    private GuiCanvas() {}

    // The area is in pixels of the window
    public static Optional<ImGuiTexture> paint(int width, int height, ImGuiCanvas.Painter painter) {
        Window window = Minecraft.getInstance().getWindow();
        int areaWidth = Math.min(width, window.getWidth());
        int areaHeight = Math.min(height, window.getHeight());

        if (areaWidth <= 0 || areaHeight <= 0) return Optional.empty();

        double guiScale = window.getGuiScale();

        return ImGuiRenderAtlas.copyNow(areaWidth, areaHeight, (atlas, x, bottom, slotWidth, slotHeight) -> {
            RenderTarget canvas = target(window.getWidth(), window.getHeight());
            render(canvas, painter, Mth.ceil(slotWidth / guiScale), Mth.ceil(slotHeight / guiScale));
            // Textures start at the bottom, and the area is at the top of the canvas
            copy(canvas, atlas, canvas.height - slotHeight, x, bottom, slotWidth, slotHeight);
        });
    }

    private static RenderTarget target(int width, int height) {
        if (target != null && (target.width != width || target.height != height)) {
            target.destroyBuffers();
            target = null;
        }

        if (target == null) {
            //? if >=26.4 {
            /*target = new TextureTarget("Mod Assembler ImGui canvas", width, height, GpuFormat.RGBA8_UNORM,
                    GpuFormat.D32_FLOAT);
            *///?} elif >=26.1 {
            /*target = new TextureTarget("Mod Assembler ImGui canvas", width, height, true);
            *///?} else {
            target = new TextureTarget(width, height, true, Minecraft.ON_OSX);
            target.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
            //?}
        }

        return target;
    }

    //? if >=26.1 {
    /*@Nullable
    public static RenderTarget targetOf(GuiRenderer drawing) {
        return drawing == renderer ? drawingInto : null;
    }

    private static void render(RenderTarget canvas, ImGuiCanvas.Painter painter, int width, int height) {
        Minecraft mc = Minecraft.getInstance();

        if (state == null) state = new GuiRenderState();

        if (renderer == null) renderer = createRenderer(mc, state);

        //? if >=26.4 {
        /^// Depth runs backwards, from 1 close by to 0 far away
        RenderSystem.getDevice().createCommandEncoder()
                .clearColorAndDepthTextures(canvas.getColorTexture(), new Vector4f(0.0F), canvas.getDepthTexture(), 0.0);
        ^///?} else {
        RenderSystem.getDevice().createCommandEncoder()
                .clearColorAndDepthTextures(canvas.getColorTexture(), 0, canvas.getDepthTexture(), 1.0);
        //?}

        RenderSystem.backupProjectionMatrix();
        drawingInto = canvas;

        try {
            painter.paint(new GuiGraphicsExtractor(mc, state, NO_MOUSE, NO_MOUSE), width, height);
            //? if >=26.4 {
            /^renderer.render();
            ^///?} else {
            if (fog == null) fog = new FogRenderer();

            renderer.render(fog.getBuffer(FogRenderer.FogMode.NONE));
            //?}
            renderer.endFrame();
        } finally {
            // Whatever a painter that failed left behind must not show up next time
            state.reset();
            drawingInto = null;
            RenderSystem.restoreProjectionMatrix();
        }
    }

    private static GuiRenderer createRenderer(Minecraft mc, GuiRenderState state) {
        //? if >=26.4 {
        /^FeatureRenderDispatcher features = mc.gameRenderer.featureRenderDispatcher();
        ^///?} else {
        FeatureRenderDispatcher features = mc.gameRenderer.getFeatureRenderDispatcher();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        //?}

        //? if neoforge {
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
        ^///?} elif >=26.4 {
        /^return new GuiRenderer(state, features, List.of(
                new GuiEntityRenderer(mc.getEntityRenderDispatcher()),
                new GuiSkinRenderer(),
                new GuiBookModelRenderer(),
                new GuiBannerResultRenderer(mc.getAtlasManager())));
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
                .copyTextureToTexture(from.getColorTexture(), to.getColorTexture(), 0, x, bottom, 0, fromBottom, width,
                        height);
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
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, readFramebuffer);
        attach(GL30.GL_READ_FRAMEBUFFER, from);
        GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, drawFramebuffer);
        attach(GL30.GL_DRAW_FRAMEBUFFER, to);
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        GL30.glBlitFramebuffer(0, fromBottom, width, fromBottom + height, x, bottom, x + width, bottom + height,
                GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);

        if (scissorTest) GL11.glEnable(GL11.GL_SCISSOR_TEST);

        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, previousRead);
        GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, previousDraw);
    }

    private static void attach(int framebuffer, RenderTarget source) {
        GL30.glFramebufferTexture2D(framebuffer, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D,
                ((GlTexture) source.getColorTexture()).glId(), 0);
    }
    //?}
    *///?} else {
    private static void render(RenderTarget canvas, ImGuiCanvas.Painter painter, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        Window window = mc.getWindow();
        // Read first, as clearing the canvas already rebinds
        int previousFramebuffer = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        GL11.glGetIntegerv(GL11.GL_VIEWPORT, PREVIOUS_VIEWPORT);
        canvas.clear(Minecraft.ON_OSX);
        canvas.bindWrite(true);

        // Set up like Minecraft's GUI pass
        RenderSystem.backupProjectionMatrix();
        RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0.0F,
                (float) (window.getWidth() / window.getGuiScale()),
                (float) (window.getHeight() / window.getGuiScale()), 0.0F, NEAR, FAR),
                VertexSorting.ORTHOGRAPHIC_Z);
        //? if >=1.21 {
        Matrix4fStack modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix();
        modelView.translation(0.0F, 0.0F, -CAMERA_DISTANCE);
        //?} else {
        /*PoseStack modelView = RenderSystem.getModelViewStack();
        modelView.pushPose();
        modelView.setIdentity();
        modelView.translate(0.0F, 0.0F, -CAMERA_DISTANCE);
        *///?}
        RenderSystem.applyModelViewMatrix();
        Lighting.setupFor3DItems();

        try {
            GuiGraphics graphics = new GuiGraphics(mc, mc.renderBuffers().bufferSource());
            painter.paint(graphics, width, height);
            graphics.flush();
        } finally {
            // In case the painter did not end its own
            RenderSystem.disableScissor();
            //? if >=1.21 {
            modelView.popMatrix();
            //?} else {
            /*modelView.popPose();
            *///?}
            RenderSystem.applyModelViewMatrix();
            RenderSystem.restoreProjectionMatrix();
            GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, previousFramebuffer);
            GlStateManager._viewport(PREVIOUS_VIEWPORT[0], PREVIOUS_VIEWPORT[1], PREVIOUS_VIEWPORT[2],
                    PREVIOUS_VIEWPORT[3]);
        }
    }

    private static void copy(RenderTarget from, RenderTarget to, int fromBottom, int x, int bottom, int width,
            int height) {
        int previousRead = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        int previousDraw = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, from.frameBufferId);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, to.frameBufferId);
        GL30.glBlitFramebuffer(0, fromBottom, width, fromBottom + height, x, bottom, x + width, bottom + height,
                GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, previousRead);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, previousDraw);
    }
    //?}
}
