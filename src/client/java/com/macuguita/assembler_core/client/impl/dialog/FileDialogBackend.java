package com.macuguita.assembler_core.client.impl.dialog;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

/**
 * Shows the system's file dialogs. The library Minecraft ships for it differs between versions, so each has its own
 * implementation. Render thread only.
 */
@ApiStatus.Internal
public final class FileDialogBackend {
    private static final Logger LOGGER = LogUtils.getLogger();

    private static boolean open;

    public enum Mode {
        OPEN,
        SAVE
    }

    private FileDialogBackend() {}

    public static CompletableFuture<Optional<Path>> show(Mode mode, String title, @Nullable Path start,
            @Nullable String filterName, List<String> extensions) {
        if (open) return CompletableFuture.completedFuture(Optional.empty());

        open = true;
        CompletableFuture<Optional<Path>> result = new CompletableFuture<>();

        try {
            //? if >=26.4 {
            /*SdlFileDialog.show(mode, startPath(start).orElse(null), filterName, extensions,
                    chosen -> finish(result, chosen));
            *///?} else {
            TinyFileDialog.show(mode, title, start, filterName, extensions, chosen -> finish(result, chosen));
            //?}
        } catch (RuntimeException | LinkageError e) {
            open = false;
            LOGGER.error("Failed to open file dialog", e);
            result.complete(Optional.empty());
        }

        return result;
    }

    // From any thread
    private static void finish(CompletableFuture<Optional<Path>> result, @Nullable String chosen) {
        Minecraft.getInstance().execute(() -> {
            open = false;
            result.complete(Optional.ofNullable(chosen).flatMap(FileDialogBackend::parsePath));
        });
    }

    private static Optional<Path> parsePath(String chosen) {
        try {
            return Optional.of(Path.of(chosen));
        } catch (InvalidPathException e) {
            LOGGER.warn("System file dialog returned an invalid path: {}", chosen, e);
            return Optional.empty();
        }
    }

    // Both libraries take a path that ends in a separator as the folder to start in
    static Optional<String> startPath(@Nullable Path start) {
        if (start == null) return Optional.empty();

        Path absolute = start.toAbsolutePath().normalize();
        String path = absolute.toString();

        return Optional.of(Files.isDirectory(absolute) && !path.endsWith(File.separator)
                ? path + File.separator
                : path);
    }
}
