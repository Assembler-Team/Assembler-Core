package com.macuguita.mod_assembler.client.impl.render;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.macuguita.mod_assembler.client.api.render.ImGuiTexture;
import com.macuguita.mod_assembler.client.impl.gpu.GpuBackend;
import com.macuguita.mod_assembler.client.impl.gpu.StraightAlphaTexture;
import com.macuguita.mod_assembler.client.impl.text.ImGuiTextCache;
import com.macuguita.mod_assembler.client.impl.texture.ImGuiTextureImpl;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.Lighting;
//? if >=26.4
//import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.Nullable;
//? if >=26.4 {
/*import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.commands.RenderPass;
import net.minecraft.client.renderer.Projection;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import net.minecraft.client.renderer.RenderPassLayouts;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import org.joml.Matrix4fStack;
import org.joml.Vector4f;
import java.util.OptionalDouble;
*///?} elif >=26.1 {
/*import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.Projection;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import org.joml.Matrix4fStack;
*///?} else {
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.vertex.VertexSorting;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
//?}
//? if >=1.21 && <26.1 {
import org.joml.Matrix4fStack;
//?} elif <1.21 {
/*import com.mojang.blaze3d.vertex.PoseStack;
*///?}

/**
 * A texture that Minecraft renders things into for an ImGui frame: items, text and entities. Each gets a slot of it,
 * handed out while the frame is built. ImGui is given a corrected copy, see {@link StraightAlphaTexture}. Slots are
 * painted at the end of the frame, or right away for things that may change before then. When a frame does not fit,
 * the texture grows for the next one. Slots only last for their frame; text is kept longer by {@link ImGuiTextCache}.
 * Render thread only.
 */
@ApiStatus.Internal
public final class ImGuiRenderAtlas {
    private static final int START_SIZE = 2048;
    // Every graphics card Minecraft runs on manages this
    private static final int MAX_SIZE = 4096;
    public static final int FULL_BRIGHT = 0xF000F0;

    private static final List<Slot> QUEUE = new ArrayList<>();
    private static final ShelfPacker PACKER = new ShelfPacker();

    private static int size = START_SIZE;
    @Nullable
    private static RenderTarget target;
    // What ImGui shows: the rendered slots, with their translucency corrected
    @Nullable
    private static StraightAlphaTexture straight;
    private static boolean cleared;
    private static boolean overflowed;

    //? if >=26.4
    //private static final SubmitNodeStorage SUBMITS = new SubmitNodeStorage();

    //? if >=26.1 {
    /*// Far enough both ways for the largest entity
    private static final float DEPTH_RANGE = 5000.0F;
    private static final Projection PROJECTION = new Projection();
    @Nullable
    private static ProjectionMatrixBuffer projectionBuffer;
    *///?} else {
    // Minecraft's GUI projection, with room for large entities
    private static final float NEAR = 1000.0F;
    private static final float FAR = 21000.0F;
    private static final float CAMERA_DISTANCE = 11000.0F;
    private static final int[] PREVIOUS_VIEWPORT = new int[4];
    //?}

    private ImGuiRenderAtlas() {}

    /**
     * Fills one slot.
     */
    @FunctionalInterface
    public interface Painter {
        void paint(Canvas canvas);
    }

    // The area to paint into, in pixels from the top left corner of the atlas
    //? if >=26.1 {
    /*public record Canvas(PoseStack pose, SubmitNodeStorage submits, int x, int y, int width, int height) {}
    *///?} else {
    public record Canvas(GuiGraphics graphics, int x, int y, int width, int height) {}
    //?}

    public record Slot(int x, int y, int width, int height, Painter painter) {}

    public static void beginFrame() {
        if (overflowed && size < MAX_SIZE) grow();

        QUEUE.clear();
        PACKER.reset();
        cleared = false;
        overflowed = false;
    }

    // Painted at the end of the frame, together with the others
    public static Optional<ImGuiTexture> queue(int width, int height, Painter painter) {
        return queueSlot(width, height, painter).map(ImGuiRenderAtlas::textureOf);
    }

    public static Optional<Slot> queueSlot(int width, int height, Painter painter) {
        Optional<Slot> slot = allocate(width, height, painter);
        slot.ifPresent(QUEUE::add);

        return slot;
    }

    // Where a slot starts in the rendered texture, counted from the bottom
    public static int bottomOf(Slot slot) {
        return size - slot.y() - slot.height();
    }

    // Painted before returning, so what is painted is captured as it is now
    public static Optional<ImGuiTexture> paintNow(int width, int height, Painter painter) {
        Optional<Slot> slot = allocate(width, height, painter);
        slot.ifPresent(value -> paint(List.of(value)));

        return slot.map(ImGuiRenderAtlas::textureOf);
    }

    // Fills a slot right away by copying into the atlas, for what cannot be painted into it directly
    static Optional<ImGuiTexture> copyNow(int width, int height, Copier copier) {
        Optional<Slot> slot = allocate(width, height, canvas -> {});

        slot.ifPresent(value -> {
            // Clears the atlas if this is the first thing in it this frame
            paint(List.of());
            copier.copyInto(target(), value.x(), bottomOf(value), value.width(), value.height());
        });

        return slot.map(ImGuiRenderAtlas::textureOf);
    }

    // The slot is given in pixels of the atlas, counted from its bottom
    @FunctionalInterface
    interface Copier {
        void copyInto(RenderTarget atlas, int x, int bottom, int width, int height);
    }

    public static void endFrame() {
        if (!QUEUE.isEmpty()) paint(QUEUE);

        if (!cleared) return;

        straight().copyTopRows(target(), PACKER.usedHeight());
        ImGuiTextCache.endFrame(target());
    }

    private static Optional<Slot> allocate(int width, int height, Painter painter) {
        int slotWidth = Math.max(1, Math.min(size, width));
        int slotHeight = Math.max(1, Math.min(size, height));

        Optional<ShelfPacker.Position> position = PACKER.add(slotWidth, slotHeight, size);

        if (position.isEmpty()) overflowed = true;

        return position.map(value -> new Slot(value.x(), value.y(), slotWidth, slotHeight, painter));
    }

    public static ImGuiTexture textureOf(Slot slot) {
        // Rendered textures start at the bottom, so the vertical coordinates are flipped
        return new ImGuiTextureImpl(straight().id(), (float) slot.x() / size, 1.0F - (float) slot.y() / size,
                (float) (slot.x() + slot.width()) / size, 1.0F - (float) (slot.y() + slot.height()) / size);
    }

    private static void grow() {
        size *= 2;

        if (target != null) {
            target.destroyBuffers();
            target = null;
        }

        if (straight != null) {
            straight.close();
            straight = null;
        }
    }

    private static RenderTarget target() {
        if (target == null) {
            //? if >=26.4 {
            /*target = new TextureTarget("Mod Assembler ImGui atlas", size, size, GpuFormat.RGBA8_UNORM,
                    GpuFormat.D32_FLOAT);
            *///?} elif >=26.1 {
            /*target = new TextureTarget("Mod Assembler ImGui atlas", size, size, true);
            *///?} else {
            target = new TextureTarget(size, size, true, Minecraft.ON_OSX);
            target.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
            //?}
        }

        return target;
    }

    private static StraightAlphaTexture straight() {
        if (straight == null) straight = GpuBackend.get().createStraightAlphaTexture(size);

        return straight;
    }

    //? if >=26.4 {
    /*private static void paint(List<Slot> slots) {
        Minecraft mc = Minecraft.getInstance();
        RenderTarget atlas = target();
        FeatureRenderDispatcher features = mc.gameRenderer.featureRenderDispatcher();

        if (projectionBuffer == null) projectionBuffer = new ProjectionMatrixBuffer("Mod Assembler ImGui atlas");

        // Depth runs backwards, from 1 close by to 0 far away
        if (!cleared) {
            RenderSystem.getDevice().createCommandEncoder()
                    .clearColorAndDepthTextures(atlas.getColorTexture(), new Vector4f(0.0F), atlas.getDepthTexture(), 0.0);
            cleared = true;
        }

        PROJECTION.setupOrtho(-DEPTH_RANGE, DEPTH_RANGE, size, size, true);
        RenderSystem.backupProjectionMatrix();
        RenderSystem.setProjectionMatrix(projectionBuffer.getBuffer(PROJECTION), ProjectionType.ORTHOGRAPHIC);
        Matrix4fStack modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix();
        modelView.identity();

        // The same steps Minecraft takes to fill its own GUI item atlas
        for (Slot slot : slots) {
            slot.painter()
                    .paint(new Canvas(new PoseStack(), SUBMITS, slot.x(), slot.y(), slot.width(), slot.height()));
            RenderPass.RenderArea area = new RenderPass.RenderArea(slot.x(), size - slot.y() - slot.height(),
                    slot.width(), slot.height());

            try (FeatureRenderDispatcher.PreparedFrame frame = features.prepareFrame(SUBMITS);
                    RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
                            () -> "Mod Assembler ImGui atlas", RenderPassLayouts.COLOR_DEPTH,
                            atlas.getColorTextureView(), Optional.empty(), atlas.getDepthTextureView(),
                            OptionalDouble.empty(), area)) {
                RenderSystem.bindDefaultUniforms(pass);
                FeatureRenderDispatcher.renderAllFeatures(pass, frame);
            }
        }

        modelView.popMatrix();
        RenderSystem.restoreProjectionMatrix();
    }
    *///?} elif >=26.1 {
    /*private static void paint(List<Slot> slots) {
        Minecraft mc = Minecraft.getInstance();
        RenderTarget atlas = target();
        FeatureRenderDispatcher features = mc.gameRenderer.getFeatureRenderDispatcher();

        if (projectionBuffer == null) projectionBuffer = new ProjectionMatrixBuffer("Mod Assembler ImGui atlas");

        if (!cleared) {
            RenderSystem.getDevice().createCommandEncoder()
                    .clearColorAndDepthTextures(atlas.getColorTexture(), 0, atlas.getDepthTexture(), 1.0);
            cleared = true;
        }

        PROJECTION.setupOrtho(-DEPTH_RANGE, DEPTH_RANGE, size, size, true);
        RenderSystem.backupProjectionMatrix();
        RenderSystem.setProjectionMatrix(projectionBuffer.getBuffer(PROJECTION), ProjectionType.ORTHOGRAPHIC);
        Matrix4fStack modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix();
        modelView.identity();
        GpuTextureView previousColor = RenderSystem.outputColorTextureOverride;
        GpuTextureView previousDepth = RenderSystem.outputDepthTextureOverride;
        RenderSystem.outputColorTextureOverride = atlas.getColorTextureView();
        RenderSystem.outputDepthTextureOverride = atlas.getDepthTextureView();

        // The same steps Minecraft takes to fill its own GUI item atlas
        for (Slot slot : slots) {
            RenderSystem.enableScissorForRenderTypeDraws(slot.x(), size - slot.y() - slot.height(), slot.width(),
                    slot.height());
            slot.painter()
                    .paint(new Canvas(new PoseStack(), features.getSubmitNodeStorage(), slot.x(), slot.y(), slot.width(),
                    slot.height()));
            features.renderAllFeatures();
            mc.renderBuffers().bufferSource().endBatch();
            RenderSystem.disableScissorForRenderTypeDraws();
        }

        RenderSystem.outputColorTextureOverride = previousColor;
        RenderSystem.outputDepthTextureOverride = previousDepth;
        modelView.popMatrix();
        RenderSystem.restoreProjectionMatrix();
    }
    *///?} else {
    private static void paint(List<Slot> slots) {
        Minecraft mc = Minecraft.getInstance();
        // Read first, as creating and clearing the atlas already rebinds
        int previousFramebuffer = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        GL11.glGetIntegerv(GL11.GL_VIEWPORT, PREVIOUS_VIEWPORT);
        RenderTarget atlas = target();

        if (!cleared) {
            atlas.clear(Minecraft.ON_OSX);
            cleared = true;
        }

        atlas.bindWrite(true);

        // Set up like Minecraft's GUI pass, with one unit per pixel of the atlas
        RenderSystem.backupProjectionMatrix();
        RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0.0F, size, size, 0.0F, NEAR, FAR),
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

        GuiGraphics graphics = new GuiGraphics(mc, mc.renderBuffers().bufferSource());

        for (Slot slot : slots) {
            // GuiGraphics#enableScissor assumes the window's GUI scale, which the atlas does not have
            RenderSystem.enableScissor(slot.x(), size - slot.y() - slot.height(), slot.width(), slot.height());
            graphics.pose().pushPose();
            slot.painter().paint(new Canvas(graphics, slot.x(), slot.y(), slot.width(), slot.height()));
            graphics.flush();
            graphics.pose().popPose();
            RenderSystem.disableScissor();
        }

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
    //?}
}
