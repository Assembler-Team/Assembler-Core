package com.macuguita.assembler_core.client.api;

import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Pattern;

import com.macuguita.assembler_core.client.impl.dialog.FileDialogBackend;
import com.mojang.blaze3d.systems.RenderSystem;
import org.jetbrains.annotations.Contract;
import org.jspecify.annotations.Nullable;

/**
 * The operating system's dialogs for choosing a file to open or to save to.
 *
 * <p>Dialogs do not block: the game keeps running while one is open, and the returned future completes on the render
 * thread once it is closed. Only one dialog can be open at a time.
 *
 * <p>Usage:
 * <pre>
 * FileDialogs.open("Load a structure", folder, "Structures", "nbt")
 *         .thenAccept(chosen -&gt; chosen.ifPresent(this::load));
 * </pre>
 *
 * <p>A filter only helps the user find files and is not enforced, so check what was chosen. Before Minecraft 26.4 there
 * is no filter on macOS, where it could keep every file from being selected. All methods must be called on the render
 * thread.
 */
public final class FileDialogs {
    private static final Pattern EXTENSION = Pattern.compile("[A-Za-z0-9_-]+(\\.[A-Za-z0-9_-]+)*");

    private FileDialogs() {}

    /**
     * Asks for an existing file, of any kind.
     *
     * @param title the title of the dialog, which some systems do not show
     * @param start the folder the dialog starts in, or a file to suggest, or null to let the system choose
     * @return the chosen file, or empty if the dialog was cancelled, could not be shown or another one was open
     */
    @Contract("_, _ -> new")
    public static CompletableFuture<Optional<Path>> open(String title, @Nullable Path start) {
        return show(FileDialogBackend.Mode.OPEN, title, start, null, List.of());
    }

    /**
     * Asks for an existing file.
     *
     * @param title      the title of the dialog, which some systems do not show
     * @param start      the folder the dialog starts in, or a file to suggest, or null to let the system choose
     * @param filterName what the files of these extensions are called, such as {@code Images}
     * @param extensions the extensions to offer, without dots, such as {@code png}
     * @return the chosen file, or empty if the dialog was cancelled, could not be shown or another one was open
     * @throws IllegalArgumentException if there is no extension, or one is not made of letters, digits, {@code _},
     *                                  {@code -} and dots between them
     */
    @Contract("_, _, _, _ -> new")
    public static CompletableFuture<Optional<Path>> open(String title, @Nullable Path start, String filterName,
            String... extensions) {
        return show(FileDialogBackend.Mode.OPEN, title, start, Objects.requireNonNull(filterName, "filterName"),
                checked(extensions));
    }

    /**
     * Asks where to save a file, of any kind. The system asks before an existing file is chosen.
     *
     * @param title the title of the dialog, which some systems do not show
     * @param start the folder the dialog starts in, or a file to suggest, or null to let the system choose
     * @return the chosen file as typed, or empty if the dialog was cancelled, could not be shown or another one was open
     */
    @Contract("_, _ -> new")
    public static CompletableFuture<Optional<Path>> save(String title, @Nullable Path start) {
        return show(FileDialogBackend.Mode.SAVE, title, start, null, List.of());
    }

    /**
     * Asks where to save a file. The system asks before an existing file is chosen. Whether an extension is added to a
     * name typed without one differs between systems.
     *
     * @param title      the title of the dialog, which some systems do not show
     * @param start      the folder the dialog starts in, or a file to suggest, or null to let the system choose
     * @param filterName what the files of these extensions are called, such as {@code Images}
     * @param extensions the extensions to offer, without dots, such as {@code png}
     * @return the chosen file as typed, or empty if the dialog was cancelled, could not be shown or another one was open
     * @throws IllegalArgumentException if there is no extension, or one is not made of letters, digits, {@code _},
     *                                  {@code -} and dots between them
     */
    @Contract("_, _, _, _ -> new")
    public static CompletableFuture<Optional<Path>> save(String title, @Nullable Path start, String filterName,
            String... extensions) {
        return show(FileDialogBackend.Mode.SAVE, title, start, Objects.requireNonNull(filterName, "filterName"),
                checked(extensions));
    }

    private static CompletableFuture<Optional<Path>> show(FileDialogBackend.Mode mode, String title,
            @Nullable Path start, @Nullable String filterName, List<String> extensions) {
        Objects.requireNonNull(title, "title");
        RenderSystem.assertOnRenderThread();

        return FileDialogBackend.show(mode, title, start, filterName, extensions);
    }

    private static List<String> checked(String[] extensions) {
        List<String> list = List.of(extensions);

        if (list.isEmpty()) throw new IllegalArgumentException("A filter needs at least one extension");

        for (String extension : list) {
            if (!EXTENSION.matcher(extension).matches()) {
                throw new IllegalArgumentException("Not a file extension without a dot: " + extension);
            }
        }

        return list;
    }
}
