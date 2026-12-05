package com.macuguita.mod_assembler.client.impl.dialog;

//? if >=26.4 {
/*import java.nio.ByteBuffer;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.Nullable;
import org.lwjgl.sdl.SDLDialog;
import org.lwjgl.sdl.SDLError;
import org.lwjgl.sdl.SDL_DialogFileCallback;
import org.lwjgl.sdl.SDL_DialogFileFilter;
import org.lwjgl.system.MemoryUtil;
import org.slf4j.Logger;

/^*
 * File dialogs through SDL, which does not block and calls back once the dialog is closed, possibly from another thread.
 * Only one is open at a time. SDL takes their title from the system.
 ^/
@ApiStatus.Internal
final class SdlFileDialog {
    private static final Logger LOGGER = LogUtils.getLogger();
    // Never freed, as SDL may still be running it when its result arrives on the render thread
    private static final SDL_DialogFileCallback CALLBACK =
            SDL_DialogFileCallback.create((userdata, files, filter) -> closed(files));

    @Nullable
    private static Request current;

    private SdlFileDialog() {}

    static void show(FileDialogBackend.Mode mode, Optional<String> start, @Nullable String filterName,
            List<String> extensions, Consumer<Optional<String>> done) {
        Request request = Request.of(start, filterName, extensions, done);
        current = request;
        long window = Minecraft.getInstance().getWindow().handle();

        if (mode == FileDialogBackend.Mode.SAVE) {
            SDLDialog.SDL_ShowSaveFileDialog(CALLBACK, 0L, window, request.filters, request.start);
        } else {
            SDLDialog.SDL_ShowOpenFileDialog(CALLBACK, 0L, window, request.filters, request.start, false);
        }
    }

    // The files are a list of strings ending in null; no list at all means that something went wrong
    private static void closed(long files) {
        Optional<String> chosen = Optional.empty();

        if (files == 0L) {
            LOGGER.error("Failed to show a file dialog: {}", SDLError.SDL_GetError());
        } else {
            long first = MemoryUtil.memGetAddress(files);

            if (first != 0L) chosen = Optional.of(MemoryUtil.memUTF8(first));
        }

        Optional<String> result = chosen;
        Minecraft.getInstance().execute(() -> {
            Request request = current;
            current = null;

            if (request == null) return;

            request.free();
            request.done.accept(result);
        });
    }

    // What SDL reads until it calls back
    private record Request(SDL_DialogFileFilter.@Nullable Buffer filters, @Nullable ByteBuffer name,
            @Nullable ByteBuffer pattern, @Nullable ByteBuffer start, Consumer<Optional<String>> done) {
        static Request of(Optional<String> start, @Nullable String filterName, List<String> extensions,
                Consumer<Optional<String>> done) {
            ByteBuffer path = start.map(MemoryUtil::memUTF8).orElse(null);

            if (filterName == null || extensions.isEmpty()) return new Request(null, null, null, path, done);

            ByteBuffer name = MemoryUtil.memUTF8(filterName);
            ByteBuffer pattern = MemoryUtil.memUTF8(String.join(";", extensions));
            SDL_DialogFileFilter.Buffer filters = SDL_DialogFileFilter.calloc(1);
            filters.get(0).name(name).pattern(pattern);

            return new Request(filters, name, pattern, path, done);
        }

        void free() {
            if (filters != null) filters.free();

            MemoryUtil.memFree(name);
            MemoryUtil.memFree(pattern);
            MemoryUtil.memFree(start);
        }
    }
}
*///?}
