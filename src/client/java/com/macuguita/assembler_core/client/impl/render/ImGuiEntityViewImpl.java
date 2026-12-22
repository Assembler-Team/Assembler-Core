package com.macuguita.assembler_core.client.impl.render;

import java.util.Objects;
import java.util.Optional;

import com.macuguita.assembler_core.client.api.render.ImGuiEntityView;
import com.macuguita.assembler_core.client.api.render.ImGuiTexture;
import com.macuguita.assembler_core.client.impl.Checks;
import com.macuguita.assembler_core.client.impl.GuiScales;
import com.macuguita.assembler_core.client.impl.ImGuiBackend;
import com.macuguita.assembler_core.client.impl.Tints;
import com.mojang.blaze3d.platform.Lighting;
import com.macuguita.imgui.ImDrawList;
import com.macuguita.imgui.ImGui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.Nullable;
import org.joml.Quaternionf;
//? if >=26.1 {
/*import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.Pose;
*///?} else {
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
//? if <1.21
//import org.joml.Matrix4f;
//?}

/**
 * Paints entities into the render atlas, with the math of Minecraft's inventory screen.
 */
@ApiStatus.Internal
public record ImGuiEntityViewImpl(Entity entity, @Nullable Float blockSize, float zoom, float offsetX, float offsetY,
        float yaw, @Nullable Target target, float alpha) implements ImGuiEntityView {
    private static final int MAX_PIXELS = 1024;
    // The distance in GUI units at which the inventory's player has turned most of the way
    private static final float LOOK_DISTANCE = 40.0F;
    private static final float LOOK_DEGREES = 20.0F;
    private static final float RAISE = 0.0625F;
    //? if <26.1 {
    // How far forward Minecraft's inventory draws its player
    private static final float DEPTH = 50.0F;
    //?}
    // How much of the area a fitted entity takes up, leaving room for arms and held items
    private static final float FIT_HEIGHT = 0.75F;
    private static final float FIT_WIDTH = 0.6F;
    // Keeps tiny entities from being blown up beyond recognition
    private static final float MIN_FIT_BLOCKS_HIGH = 0.5F;
    private static final float MIN_FIT_BLOCKS_WIDE = 0.3F;

    private record Target(float x, float y) {}

    // The angles the inventory screen derives from the mouse position
    private record Look(float horizontal, float vertical) {}

    public static ImGuiEntityView of(Entity entity) {
        return new ImGuiEntityViewImpl(entity, null, 1.0F, 0.0F, 0.0F, 0.0F, null, 1.0F);
    }

    @Override
    public ImGuiEntityView withBlockSize(float size) {
        Checks.requirePositive(size, "Block size");

        return new ImGuiEntityViewImpl(entity, size, zoom, offsetX, offsetY, yaw, target, alpha);
    }

    @Override
    public ImGuiEntityView withZoom(float zoom) {
        Checks.requirePositive(zoom, "Zoom");

        return new ImGuiEntityViewImpl(entity, blockSize, zoom, offsetX, offsetY, yaw, target, alpha);
    }

    @Override
    public ImGuiEntityView withOffset(float x, float y) {
        Checks.requireFinite(x, "Horizontal offset");
        Checks.requireFinite(y, "Vertical offset");

        return new ImGuiEntityViewImpl(entity, blockSize, zoom, x, y, yaw, target, alpha);
    }

    @Override
    public ImGuiEntityView withYaw(float degrees) {
        Checks.requireFinite(degrees, "Yaw");

        return new ImGuiEntityViewImpl(entity, blockSize, zoom, offsetX, offsetY, degrees, target, alpha);
    }

    @Override
    public ImGuiEntityView lookingAt(float screenX, float screenY) {
        Checks.requireFinite(screenX, "Target X");
        Checks.requireFinite(screenY, "Target Y");

        return new ImGuiEntityViewImpl(entity, blockSize, zoom, offsetX, offsetY, yaw,
                new Target(screenX, screenY), alpha);
    }

    @Override
    public ImGuiEntityView withAlpha(float alpha) {
        Checks.requireOpacity(alpha);

        return new ImGuiEntityViewImpl(entity, blockSize, zoom, offsetX, offsetY, yaw, target, alpha);
    }

    @Override
    public void image(float width, float height) {
        requireArea(width, height);
        ImGuiBackend.requireFrame();

        float x = ImGui.getCursorScreenPosX();
        float y = ImGui.getCursorScreenPosY();
        ImGui.dummy(width, height);

        if (ImGui.isItemVisible()) draw(ImGui.getWindowDrawList(), x, y, width, height);
    }

    @Override
    public void draw(ImDrawList drawList, float x, float y, float width, float height) {
        Objects.requireNonNull(drawList, "drawList");
        requireArea(width, height);
        ImGuiBackend.requireFrame();

        if (Minecraft.getInstance().level == null || alpha <= 0.0F) return;

        float framebufferScale = GuiScales.framebufferScale();
        // Very large views are rendered at a lower resolution
        float pixelsPerUnit = Math.min(framebufferScale, MAX_PIXELS / Math.max(width, height));
        float size = (blockSize != null ? blockSize : fit(width, height)) * zoom;
        Look look = target != null ? look(target, x + width / 2.0F, y + height / 2.0F) : new Look(0.0F, 0.0F);

        Optional<ImGuiTexture> slot = RenderAtlas.paintNow(Math.round(width * pixelsPerUnit),
                Math.round(height * pixelsPerUnit), canvas -> {
                    float centerX = canvas.x() + canvas.width() / 2.0F + offsetX * pixelsPerUnit;
                    float centerY = canvas.y() + canvas.height() / 2.0F + offsetY * pixelsPerUnit;
                    paint(canvas, centerX, centerY, size * pixelsPerUnit, look);
                });

        int tint = Tints.opacity(alpha);
        slot.ifPresent(texture -> texture.draw(drawList, x, y, width, height, tint));
    }

    private float fit(float width, float height) {
        return Math.min(height * FIT_HEIGHT / Math.max(MIN_FIT_BLOCKS_HIGH, entity.getBbHeight()),
                width * FIT_WIDTH / Math.max(MIN_FIT_BLOCKS_WIDE, entity.getBbWidth()));
    }

    private static Look look(Target point, float centerX, float centerY) {
        float reach = LOOK_DISTANCE * GuiScales.guiPixel();

        return new Look((float) Math.atan((centerX - point.x()) / reach),
                (float) Math.atan((centerY - point.y()) / reach));
    }

    private static Quaternionf tilt(Look look) {
        return new Quaternionf().rotateX(look.vertical() * LOOK_DEGREES * (float) (Math.PI / 180.0));
    }

    // Models are upside down in GUI coordinates. Living entities turn themselves, others are turned here.
    private Quaternionf orientation(Quaternionf tilt) {
        Quaternionf orientation = new Quaternionf().rotateZ((float) Math.PI).mul(tilt);

        if (!(entity instanceof LivingEntity)) orientation.rotateY((float) Math.toRadians(yaw));

        return orientation;
    }

    //? if >=26.1 {
    /*private void paint(RenderAtlas.Canvas canvas, float centerX, float centerY, float scale, Look look) {
        Minecraft mc = Minecraft.getInstance();
        EntityRenderDispatcher dispatcher = mc.getEntityRenderDispatcher();
        EntityRenderState state = dispatcher.getRenderer(entity).createRenderState(entity, 1.0F);
        state.shadowPieces.clear();
        state.outlineColor = 0;

        if (state instanceof LivingEntityRenderState living) {
            living.bodyRot = 180.0F + yaw + look.horizontal() * LOOK_DEGREES;
            living.yRot = look.horizontal() * LOOK_DEGREES;
            living.xRot = living.pose == Pose.FALL_FLYING ? 0.0F : -look.vertical() * LOOK_DEGREES;
        }

        Quaternionf tilt = tilt(look);
        mc.gameRenderer.getLighting().setupFor(Lighting.Entry.ENTITY_IN_UI);
        canvas.pose().translate(centerX, centerY, 0.0F);
        canvas.pose().scale(scale, scale, -scale);
        canvas.pose().translate(0.0F, state.boundingBoxHeight / 2.0F + RAISE, 0.0F);
        //? if >=26.4 {
        /^canvas.pose().rotate(orientation(tilt));
        ^///?} else {
        canvas.pose().mulPose(orientation(tilt));
        //?}

        CameraRenderState camera = new CameraRenderState();
        camera.orientation = tilt.conjugate(new Quaternionf()).rotateY((float) Math.PI);
        dispatcher.submit(state, camera, 0.0, 0.0, 0.0, canvas.pose(), canvas.submits());
    }
    *///?} else {
    private void paint(RenderAtlas.Canvas canvas, float centerX, float centerY, float scale, Look look) {
        if (!(entity instanceof LivingEntity living)) {
            render(canvas, centerX, centerY, scale, look);
            return;
        }

        float bodyYaw = living.yBodyRot;
        float entityYaw = living.getYRot();
        float pitch = living.getXRot();
        float previousHeadYaw = living.yHeadRotO;
        float headYaw = living.yHeadRot;

        living.yBodyRot = 180.0F + yaw + look.horizontal() * LOOK_DEGREES;
        living.setYRot(180.0F + yaw + look.horizontal() * LOOK_DEGREES * 2.0F);
        living.setXRot(-look.vertical() * LOOK_DEGREES);
        living.yHeadRot = living.getYRot();
        living.yHeadRotO = living.getYRot();

        try {
            render(canvas, centerX, centerY, scale, look);
        } finally {
            living.yBodyRot = bodyYaw;
            living.setYRot(entityYaw);
            living.setXRot(pitch);
            living.yHeadRotO = previousHeadYaw;
            living.yHeadRot = headYaw;
        }
    }

    // runAsFancy is deprecated, but it is what the inventory screen uses to keep translucent parts in this target
    @SuppressWarnings("deprecation")
    private void render(RenderAtlas.Canvas canvas, float centerX, float centerY, float scale, Look look) {
        PoseStack pose = canvas.graphics().pose();
        Quaternionf tilt = tilt(look);
        pose.translate(centerX, centerY, DEPTH);
        //? if >=1.21 {
        pose.scale(scale, scale, -scale);
        //?} else {
        /*pose.mulPoseMatrix(new Matrix4f().scaling(scale, scale, -scale));
        *///?}
        pose.translate(0.0F, entity.getBbHeight() / 2.0F + RAISE, 0.0F);
        pose.mulPose(orientation(tilt));
        Lighting.setupForEntityInInventory();

        EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        //? if >=1.21 {
        dispatcher.overrideCameraOrientation(tilt.conjugate(new Quaternionf()).rotateY((float) Math.PI));
        //?} else {
        /*dispatcher.overrideCameraOrientation(tilt.conjugate(new Quaternionf()));
        *///?}
        dispatcher.setRenderShadow(false);

        try {
            RenderSystem.runAsFancy(() -> dispatcher.render(entity, 0.0, 0.0, 0.0, 0.0F, 1.0F, pose,
                    canvas.graphics().bufferSource(), RenderAtlas.FULL_BRIGHT));
            canvas.graphics().flush();
        } finally {
            dispatcher.setRenderShadow(true);
            Lighting.setupFor3DItems();
        }
    }
    //?}

    private static void requireArea(float width, float height) {
        Checks.requirePositive(width, "Width");
        Checks.requirePositive(height, "Height");
    }
}
