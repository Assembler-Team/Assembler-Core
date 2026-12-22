package com.macuguita.assembler_core.client.impl.gpu;

//? if >=26.4 {
/*import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.macuguita.assembler_core.impl.AssemblerCoreConstants;
import com.macuguita.imgui.ImDrawData;
import com.macuguita.imgui.ImFontAtlas;
import com.macuguita.imgui.ImGui;
import com.macuguita.imgui.ImVec4;
import com.macuguita.imgui.flag.ImGuiBackendFlags;
import com.macuguita.imgui.type.ImInt;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.IndexType;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPassLayouts;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.Nullable;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

/^*
 * Draws Dear ImGui with Blaze3D, Minecraft's own layer over Vulkan and OpenGL. imgui-java has no backend for it, so
 * this is one.
 *
 * <pre>
 * every frame:
 *     copy what Minecraft rendered into a texture of our own, so that screenshots stay without Dear ImGui
 *     upload the vertices and indices of every draw list
 *     draw them onto the copy, which Minecraft then shows in place of its own
 * </pre>
 ^/
@ApiStatus.Internal
public final class BlazeGpuBackend implements GpuBackend {
    // Two floats of position, two of texture coordinates and four bytes of color, as Dear ImGui lays them out
    private static final VertexFormat VERTEX_FORMAT = VertexFormat.builder(0)
            .addAttribute("Position", GpuFormat.RG32_FLOAT)
            .addAttribute("UV0", GpuFormat.RG32_FLOAT)
            .addAttribute("Color", GpuFormat.RGBA8_UNORM)
            .build();
    private static final String UNIFORM = "ImGuiInfo";
    private static final String SAMPLER = "Sampler0";
    // A block of a scale and a translation
    private static final int UNIFORM_SIZE = 16;
    private static final int VERTEX_SIZE = 20;
    private static final int INDEX_SIZE = 2;
    private static final int QUAD_VERTICES = 6;

    private static final RenderPipeline PIPELINE =
            pipeline("imgui", new ColorTargetState(BlendFunction.TRANSLUCENT), null);
    private static final RenderPipeline OPACITY_PIPELINE =
            pipeline("imgui_opacity", new ColorTargetState(BlendFunction.TRANSLUCENT), "OPACITY_TEXTURE");
    private static final RenderPipeline STRAIGHT_PIPELINE =
            pipeline("imgui_straight_alpha", ColorTargetState.DEFAULT, "STRAIGHT_ALPHA");

    // What Minecraft shows instead of its own image, for the frame being rendered
    @Nullable
    private static GpuTextureView presented;

    private final BlazeTextures textures = new BlazeTextures();
    private final ImVec4 clip = new ImVec4();
    @Nullable
    private RenderTarget screen;
    @Nullable
    private GpuTexture fonts;
    @Nullable
    private GpuTextureView fontsView;

    private enum FontFormat {
        OPACITY(GpuFormat.R8_UNORM, true),
        COLOR(GpuFormat.RGBA8_UNORM, false);

        private final GpuFormat gpuFormat;
        private final boolean opacity;

        FontFormat(GpuFormat gpuFormat, boolean opacity) {
            this.gpuFormat = gpuFormat;
            this.opacity = opacity;
        }
    }

    BlazeGpuBackend() {
        ImGui.getIO().addBackendFlags(ImGuiBackendFlags.RendererHasVtxOffset);
        // Until fonts are asked for, only Dear ImGui's own is in the atlas
        ImFontAtlas atlas = ImGui.getIO().getFonts();
        ImInt width = new ImInt();
        ImInt height = new ImInt();
        ByteBuffer pixels = atlas.getTexDataAsAlpha8(width, height);

        if (!uploadOpacityFonts(atlas, pixels, width.get(), height.get())) {
            throw new IllegalStateException("Failed to upload the font texture of Dear ImGui");
        }
    }

    // The image Dear ImGui was drawn onto this frame, or the given one if it was not drawn
    public static GpuTextureView takePresented(GpuTextureView original) {
        GpuTextureView result = presented != null && !presented.isClosed() ? presented : original;
        presented = null;

        return result;
    }

    static GpuSampler unsmoothed() {
        return RenderSystem.getSamplerCache().getRepeat(FilterMode.NEAREST);
    }

    private static RenderPipeline pipeline(String name, ColorTargetState target, @Nullable String define) {
        ResourceLocation shader = ResourceLocation.fromNamespaceAndPath(AssemblerCoreConstants.MOD_ID, "imgui");
        RenderPipeline.Builder builder = RenderPipeline.builder()
                .withLocation(ResourceLocation.fromNamespaceAndPath(AssemblerCoreConstants.MOD_ID, "pipeline/" + name))
                .withVertexShader(shader)
                .withFragmentShader(shader)
                .withBindGroupLayout(BindGroupLayout.builder()
                        .withUniform(UNIFORM, UniformType.UNIFORM_BUFFER)
                        .withUniform(SAMPLER, UniformType.COMBINED_IMAGE_SAMPLER)
                        .build())
                .withVertexBinding(0, VERTEX_FORMAT)
                .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
                .withColorTargetState(target)
                .withCull(false);

        if (define != null) builder.withShaderDefine(define);

        return builder.build();
    }

    @Override
    public void newFrame() {
        textures.forgetClosed();
    }

    @Override
    public long textureId(ResourceLocation location) {
        TextureHandle texture = Minecraft.getInstance().getTextureManager().getTexture(location);

        return textures.number(texture.textureView(), unsmoothed(), false);
    }

    @Override
    public StraightAlphaTexture createStraightAlphaTexture(int size) {
        return new BlazeStraightAlphaTexture(size, textures);
    }

    @Override
    public void copyStraightAlpha(RenderTarget source, List<StraightAlphaTexture.Copy> copies) {
        if (copies.isEmpty()) return;

        Map<BlazeStraightAlphaTexture, List<StraightAlphaTexture.Copy>> byTarget = new LinkedHashMap<>();
        copies.forEach(copy -> byTarget
                .computeIfAbsent((BlazeStraightAlphaTexture) copy.target(), target -> new ArrayList<>())
                .add(copy));
        GpuTextureView sourceView = Objects.requireNonNull(source.getColorTextureView(), "source color texture view");
        byTarget.forEach((target, areas) -> copyInto(sourceView, target, areas));
    }

    // Draws a quad for every area, whose texture coordinates are the pixels to read
    private static void copyInto(GpuTextureView source, BlazeStraightAlphaTexture target,
            List<StraightAlphaTexture.Copy> areas) {
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        ByteBuffer data = MemoryUtil.memAlloc(areas.size() * QUAD_VERTICES * VERTEX_SIZE);
        GpuBufferSlice vertices;

        try {
            for (StraightAlphaTexture.Copy area : areas) {
                corner(data, area, 0, 0);
                corner(data, area, 1, 0);
                corner(data, area, 1, 1);
                corner(data, area, 0, 0);
                corner(data, area, 1, 1);
                corner(data, area, 0, 1);
            }

            vertices = encoder.transientMemory().uploadGpu(data.flip(), Integer.BYTES, GpuBuffer.USAGE_VERTEX);
        } finally {
            MemoryUtil.memFree(data);
        }

        // From pixels counted from the bottom left corner
        float scale = 2.0F / target.size();
        GpuBufferSlice uniform = uniform(encoder, scale, scale, -1.0F, -1.0F);

        try (RenderPass pass = encoder.createRenderPass(() -> "Assembler Core straight alpha",
                RenderPassLayouts.COLOR_ONLY, target.view(), Optional.empty())) {
            if (!setPipeline(pass, STRAIGHT_PIPELINE)) return;

            pass.setUniform(UNIFORM, uniform);
            pass.setUniform(SAMPLER, source, unsmoothed());
            pass.setVertexBuffer(0, vertices);
            pass.draw(areas.size() * QUAD_VERTICES, 1, 0, 0);
        }
    }

    private static void corner(ByteBuffer data, StraightAlphaTexture.Copy area, int right, int top) {
        data.putFloat(area.x() + right * area.width())
                .putFloat(area.y() + top * area.height())
                .putFloat(area.sourceX() + right * area.width())
                .putFloat(area.sourceY() + top * area.height())
                .putInt(-1);
    }

    private static GpuBufferSlice uniform(CommandEncoder encoder, float scaleX, float scaleY, float x, float y) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            ByteBuffer data = stack.malloc(UNIFORM_SIZE);
            data.putFloat(scaleX).putFloat(scaleY).putFloat(x).putFloat(y).flip();

            return encoder.transientMemory().uploadGpu(data,
                    RenderSystem.getDevice().getDeviceInfo().limits().minUniformOffsetAlignment(),
                    GpuBuffer.USAGE_UNIFORM);
        }
    }

    // False while the pipeline's shader cannot be had
    private static boolean setPipeline(RenderPass pass, RenderPipeline pipeline) {
        CompiledRenderPipeline compiled = RenderSystem.getCompiledPipelineNullable(pipeline, pass.activeSubpass());

        if (compiled == null) return false;

        pass.setPipeline(compiled);

        return true;
    }

    @Override
    public void render(ImDrawData drawData) {
        float width = drawData.getDisplaySizeX();
        float height = drawData.getDisplaySizeY();
        RenderTarget main = Minecraft.getInstance().gameRenderer.mainRenderTarget();

        GpuTexture mainColor = main.getColorTexture();

        if (width <= 0.0F || height <= 0.0F || mainColor == null) return;

        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        RenderTarget target = screen(main.width, main.height);
        GpuTexture targetColor = Objects.requireNonNull(target.getColorTexture(), "target color texture");
        encoder.copyTextureToTexture(mainColor, targetColor, 0, 0, 0, 0, 0, main.width, main.height);

        // Uploading is not possible while a render pass is open
        List<DrawList> lists = new ArrayList<>(drawData.getCmdListsCount());

        for (int i = 0; i < drawData.getCmdListsCount(); i++) {
            if (drawData.getCmdListVtxBufferSize(i) <= 0 || drawData.getCmdListIdxBufferSize(i) <= 0) continue;

            // imgui-java returns one shared backing buffer, so upload vertices before requesting indices
            GpuBufferSlice vertices = encoder.transientMemory().uploadGpu(
                    drawData.getCmdListVtxBufferData(i).order(ByteOrder.nativeOrder()), Integer.BYTES,
                    GpuBuffer.USAGE_VERTEX);
            GpuBufferSlice indices = encoder.transientMemory().uploadGpu(
                    drawData.getCmdListIdxBufferData(i).order(ByteOrder.nativeOrder()), Integer.BYTES,
                    GpuBuffer.USAGE_INDEX);
            lists.add(new DrawList(i, vertices, indices));
        }

        if (lists.isEmpty()) return;

        // Dear ImGui counts from the top left corner
        float left = drawData.getDisplayPosX();
        float top = drawData.getDisplayPosY();
        GpuBufferSlice uniform = uniform(encoder, 2.0F / width, -2.0F / height, -1.0F - left * 2.0F / width,
                1.0F + top * 2.0F / height);

        GpuTextureView targetView = Objects.requireNonNull(target.getColorTextureView(), "target color texture view");

        try (RenderPass pass = encoder.createRenderPass(() -> "Assembler Core ImGui", RenderPassLayouts.COLOR_ONLY,
                targetView, Optional.empty())) {
            for (DrawList list : lists) {
                draw(pass, drawData, list, uniform, target);
            }
        }

        presented = targetView;
    }

    private void draw(RenderPass pass, ImDrawData drawData, DrawList list, GpuBufferSlice uniform,
            RenderTarget target) {
        int index = list.index();
        float scaleX = drawData.getFramebufferScaleX();
        float scaleY = drawData.getFramebufferScaleY();
        float left = drawData.getDisplayPosX();
        float top = drawData.getDisplayPosY();

        for (int command = 0; command < drawData.getCmdListCmdBufferSize(index); command++) {
            drawData.getCmdListCmdBufferClipRect(clip, index, command);
            int x0 = Math.max(0, (int) ((clip.x - left) * scaleX));
            int y0 = Math.max(0, (int) ((clip.y - top) * scaleY));
            int x1 = Math.min(target.width, (int) ((clip.z - left) * scaleX));
            int y1 = Math.min(target.height, (int) ((clip.w - top) * scaleY));

            if (x1 <= x0 || y1 <= y0) continue;

            Optional<BlazeTextures.Texture> found =
                    textures.get(drawData.getCmdListCmdBufferTextureId(index, command));

            if (found.isEmpty()) continue;

            BlazeTextures.Texture texture = found.get();

            if (!setPipeline(pass, texture.opacity() ? OPACITY_PIPELINE : PIPELINE)) continue;

            pass.setUniform(UNIFORM, uniform);
            pass.setUniform(SAMPLER, texture.view(), texture.sampler());
            pass.enableScissor(x0, target.height - y1, x1 - x0, y1 - y0);
            pass.setVertexBuffer(0, list.vertices());
            pass.setIndexBuffer(list.indices().buffer(), IndexType.SHORT);
            int firstIndex = (int) (list.indices().offset() / INDEX_SIZE)
                    + drawData.getCmdListCmdBufferIdxOffset(index, command);
            pass.drawIndexed(drawData.getCmdListCmdBufferElemCount(index, command), 1, firstIndex,
                    drawData.getCmdListCmdBufferVtxOffset(index, command), 0);
        }
    }

    private RenderTarget screen(int width, int height) {
        if (screen == null) {
            screen = new TextureTarget("Assembler Core ImGui screen", width, height, GpuFormat.RGBA8_UNORM, null);
        } else if (screen.width != width || screen.height != height) {
            screen.resize(width, height);
        }

        return screen;
    }

    @Override
    public boolean supportsOpacityFonts() {
        return true;
    }

    @Override
    public boolean uploadOpacityFonts(ImFontAtlas atlas, ByteBuffer pixels, int width, int height) {
        return uploadFonts(atlas, pixels, width, height, FontFormat.OPACITY);
    }

    @Override
    public boolean uploadColorFonts(ImFontAtlas atlas) {
        ImInt width = new ImInt();
        ImInt height = new ImInt();
        ByteBuffer pixels = atlas.getTexDataAsRGBA32(width, height);

        return uploadFonts(atlas, pixels, width.get(), height.get(), FontFormat.COLOR);
    }

    private boolean uploadFonts(ImFontAtlas atlas, ByteBuffer pixels, int width, int height, FontFormat format) {
        if (fontsView != null) fontsView.close();
        if (fonts != null) fonts.close();

        fontsView = null;
        fonts = null;
        textures.forgetClosed();

        GpuDevice device = RenderSystem.getDevice();
        int limit = device.getDeviceInfo().limits().maxTextureSize();

        if (width > limit || height > limit) return false;

        fonts = device.createTexture("Assembler Core ImGui fonts",
                GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_COPY_DST, format.gpuFormat, width, height, 1, 1);
        fontsView = device.createTextureView(fonts);
        device.createCommandEncoder().writeToTexture(fonts, pixels, 0, 0, 0, 0, width, height);
        atlas.setTexID(textures.number(fontsView,
                RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR), format.opacity));
        // The pixels are on the graphics card now
        atlas.clearTexData();

        return true;
    }

    @Override
    public void close() {
        presented = null;

        if (fontsView != null) {
            fontsView.close();
            fontsView = null;
        }

        if (fonts != null) {
            fonts.close();
            fonts = null;
        }

        if (screen != null) {
            screen.destroyBuffers();
            screen = null;
        }

        textures.forgetClosed();
    }

    // The vertices and indices of one draw list, uploaded
    private record DrawList(int index, GpuBufferSlice vertices, GpuBufferSlice indices) {}
}
*///?}
