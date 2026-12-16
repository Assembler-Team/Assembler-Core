package com.macuguita.mod_assembler.client.impl.text;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.macuguita.mod_assembler.client.api.render.ImGuiTexture;
import com.macuguita.mod_assembler.client.impl.render.RenderAtlas;
import com.macuguita.mod_assembler.client.impl.render.ShelfPacker;
import com.macuguita.mod_assembler.client.impl.gpu.GpuBackend;
import com.macuguita.mod_assembler.client.impl.gpu.StraightAlphaTexture;
import com.macuguita.mod_assembler.client.impl.texture.ImGuiTextureImpl;
import com.macuguita.mod_assembler.impl.text.effect.StyleEffects;
import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.ApiStatus;
//? if >=26.1
//import net.minecraft.network.chat.FontDescription;

/**
 * Keeps rendered lines of text between frames, so a line is only rendered again when it looks different.
 *
 * <p>A new line is rendered into the {@link RenderAtlas} like everything else, then copied onto a page of this
 * cache, where it stays:
 * <pre>
 * 1. request a line: if an identical one is on a page, use that and mark the page as used
 * 2. otherwise render it into the atlas, and reserve room for it on a page
 * 3. at the end of the frame, copy the new lines from the atlas to their pages
 * </pre>
 *
 * <p>Pages are added as needed. Room is regained by emptying whole pages that have not been used lately. Everything
 * is forgotten whenever the fonts may have changed: while resources reload, and after any frame without Dear ImGui,
 * such as one showing a screen of Minecraft's options. Obfuscated text and glyphs that are not from a font, which
 * change on their own, are never kept. Render thread only.
 */
@ApiStatus.Internal
public final class TextCache {
    private static final int PAGE_SIZE = 2048;
    // Each page takes 16 MiB of video memory
    private static final int MAX_PAGES = 8;

    private static final Map<Key, Entry> ENTRIES = new HashMap<>();
    private static final List<Page> PAGES = new ArrayList<>();
    // New lines, waiting for the atlas to be painted
    private static final List<StraightAlphaTexture.Copy> PENDING = new ArrayList<>();

    private static long frame;
    private static boolean full;

    private TextCache() {}

    // Everything besides its glyphs that decides how a line is rendered
    record Look(int color, boolean shadow, float pixelsPerFontPixel) {}

    private record Run(int start, Style style) {}

    private record Key(String glyphs, List<Run> runs, Look look) {}

    private record Entry(Page page, ImGuiTexture texture) {}

    private static final class Page {
        private final StraightAlphaTexture texture = GpuBackend.get().createStraightAlphaTexture(PAGE_SIZE);
        private final ShelfPacker packer = new ShelfPacker();
        private long lastUsed;
    }

    private record Room(Page page, ShelfPacker.Position position) {}

    public static void beginFrame() {
        frame++;

        // Lines still waiting belong to a frame that was never painted. A full cache starts over to close its gaps.
        boolean reloading = Minecraft.getInstance().getOverlay() != null;

        if (full || !PENDING.isEmpty() || reloading) clear();
    }

    public static void clear() {
        ENTRIES.clear();
        PENDING.clear();

        for (Page page : PAGES) {
            page.packer.reset();
            page.lastUsed = 0L;
        }

        full = false;
    }

    public static void close() {
        ENTRIES.clear();
        PENDING.clear();

        for (Page page : PAGES) {
            page.texture.close();
        }

        PAGES.clear();
        full = false;
    }

    // The pages as they are, for debugging
    public static List<ImGuiTexture> pageTextures() {
        List<ImGuiTexture> textures = new ArrayList<>(PAGES.size());

        // Rendered textures start at the bottom
        for (Page page : PAGES) {
            textures.add(new ImGuiTextureImpl(page.texture.id(), 0.0F, 1.0F, 1.0F, 0.0F));
        }

        return textures;
    }

    static Optional<ImGuiTexture> request(FormattedCharSequence line, Look look, int width, int height,
            RenderAtlas.Painter painter) {
        if (width > PAGE_SIZE || height > PAGE_SIZE) return RenderAtlas.queue(width, height, painter);

        Optional<Key> key = key(line, look);

        if (key.isEmpty()) return RenderAtlas.queue(width, height, painter);

        Entry entry = ENTRIES.get(key.get());

        if (entry != null) {
            entry.page().lastUsed = frame;
            return Optional.of(entry.texture());
        }

        return RenderAtlas.queueSlot(width, height, painter).map(slot -> keep(key.get(), slot));
    }

    public static void endFrame(RenderTarget atlas) {
        if (PENDING.isEmpty()) return;

        GpuBackend.get().copyStraightAlpha(atlas, PENDING);
        PENDING.clear();
    }

    private static ImGuiTexture keep(Key key, RenderAtlas.Slot slot) {
        Optional<Room> room = findRoom(slot.width(), slot.height());

        // Without room, the line is shown straight from the atlas
        if (room.isEmpty()) {
            full = true;
            return RenderAtlas.textureOf(slot);
        }

        Page page = room.get().page();
        int x = room.get().position().x();
        int y = room.get().position().y();
        int bottom = PAGE_SIZE - y - slot.height();
        PENDING.add(new StraightAlphaTexture.Copy(page.texture, slot.x(), RenderAtlas.bottomOf(slot), x, bottom,
                slot.width(), slot.height()));
        page.lastUsed = frame;

        // Rendered textures start at the bottom, so the vertical coordinates are flipped
        ImGuiTexture texture = new ImGuiTextureImpl(page.texture.id(), (float) x / PAGE_SIZE,
                1.0F - (float) y / PAGE_SIZE, (float) (x + slot.width()) / PAGE_SIZE,
                (float) bottom / PAGE_SIZE);
        ENTRIES.put(key, new Entry(page, texture));

        return texture;
    }

    private static Optional<Room> findRoom(int width, int height) {
        Page oldest = null;

        for (Page page : PAGES) {
            Optional<ShelfPacker.Position> position = page.packer.add(width, height, PAGE_SIZE);

            if (position.isPresent()) return Optional.of(new Room(page, position.get()));

            if (oldest == null || page.lastUsed < oldest.lastUsed) oldest = page;
        }

        // A page left alone for a whole frame is reused before more memory is taken. One used in this frame never is.
        if (oldest != null && oldest.lastUsed < frame - 1) return emptied(oldest, width, height);

        if (PAGES.size() < MAX_PAGES) {
            Page page = new Page();
            PAGES.add(page);
            return emptied(page, width, height);
        }

        if (oldest != null && oldest.lastUsed < frame) return emptied(oldest, width, height);

        return Optional.empty();
    }

    private static Optional<Room> emptied(Page page, int width, int height) {
        ENTRIES.values().removeIf(entry -> entry.page() == page);
        page.packer.reset();

        return page.packer.add(width, height, PAGE_SIZE).map(position -> new Room(page, position));
    }

    // Empty for lines that can change while looking the same here
    private static Optional<Key> key(FormattedCharSequence line, Look look) {
        StringBuilder glyphs = new StringBuilder();
        List<Run> runs = new ArrayList<>();

        boolean stable = line.accept((index, style, codePoint) -> {
            if (!isStable(style)) return false;

            if (runs.isEmpty() || !runs.get(runs.size() - 1).style().equals(style)) {
                runs.add(new Run(glyphs.length(), style));
            }

            glyphs.appendCodePoint(codePoint);
            return true;
        });

        return stable ? Optional.of(new Key(glyphs.toString(), runs, look)) : Optional.empty();
    }

    private static boolean isStable(Style style) {
        //? if >=26.1 {
        /*// Other glyph sources are sprites, which may be animated, and player heads, whose skins load later
        return !style.isObfuscated() && style.getFont() instanceof FontDescription.Resource
                && StyleEffects.of(style).isEmpty();
        *///?} else {
        return !style.isObfuscated() && StyleEffects.of(style).isEmpty();
        //?}
    }
}
