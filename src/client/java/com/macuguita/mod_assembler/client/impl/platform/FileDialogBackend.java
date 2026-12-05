package com.macuguita.mod_assembler.client.impl.platform;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.Nullable;

/**
 * Shows the system's file dialogs. The library Minecraft ships for it differs between versions, so each has its own
 * implementation. Render thread only.
 */
@ApiStatus.Internal
public final class FileDialogBackend {
    private static boolean open;

    private FileDialogBackend() {}

    public static CompletableFuture<Optional<Path>> show(boolean save, String title, @Nullable Path start,
            @Nullable String filterName, List<String> extensions) {
        if (open) return CompletableFuture.completedFuture(Optional.empty());

        open = true;
        CompletableFuture<Optional<Path>> result = new CompletableFuture<>();

        //? if >=26.4 {
        /*SdlFileDialog.show(save, startPath(start), filterName, extensions, chosen -> finish(result, chosen));
        *///?} else {
        TinyFileDialog.show(save, title, startPath(start), filterName, extensions, chosen -> finish(result, chosen));
        //?}

        return result;
    }

    // From any thread
    private static void finish(CompletableFuture<Optional<Path>> result, @Nullable String chosen) {
        Minecraft.getInstance().execute(() -> {
            open = false;
            result.complete(Optional.ofNullable(chosen).map(Path::of));
        });
    }

    // Both libraries take a path that ends in a separator as the folder to start in
    @Nullable
    private static String startPath(@Nullable Path start) {
        if (start == null) return null;

        Path absolute = start.toAbsolutePath().normalize();
        String path = absolute.toString();

        return Files.isDirectory(absolute) && !path.endsWith(File.separator) ? path + File.separator : path;
    }
}
