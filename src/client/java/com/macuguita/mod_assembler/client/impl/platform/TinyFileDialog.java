package com.macuguita.mod_assembler.client.impl.platform;

//? if <26.4 {
import java.util.List;
import java.util.function.Consumer;

import com.mojang.logging.LogUtils;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.Nullable;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.Platform;
import org.lwjgl.util.tinyfd.TinyFileDialogs;
import org.slf4j.Logger;

/**
 * File dialogs through tiny file dialogs. Its calls block until the dialog is closed, so they get a thread of their own.
 */
@ApiStatus.Internal
final class TinyFileDialog {
    private static final Logger LOGGER = LogUtils.getLogger();

    private TinyFileDialog() {}

    static void show(boolean save, String title, @Nullable String start, @Nullable String filterName,
            List<String> extensions, Consumer<@Nullable String> done) {
        Thread thread = new Thread(() -> {
            String chosen = null;

            try {
                chosen = ask(save, title, start, filterName, extensions);
            } catch (RuntimeException | LinkageError e) {
                LOGGER.error("Failed to show a file dialog", e);
            } finally {
                done.accept(chosen);
            }
        }, "Mod Assembler file dialog");
        thread.setDaemon(true);
        thread.start();
    }

    @Nullable
    private static String ask(boolean save, String title, @Nullable String start, @Nullable String filterName,
            List<String> extensions) {
        // The library refuses to pass quotes on to the system
        String path = start == null || !start.equals(withoutQuotes(start)) ? null : start;

        try (MemoryStack stack = MemoryStack.stackPush()) {
            PointerBuffer patterns = null;
            String description = null;

            // On macOS the library's filters can leave no file selectable
            if (filterName != null && Platform.get() != Platform.MACOSX) {
                patterns = stack.mallocPointer(extensions.size());

                for (String extension : extensions) {
                    patterns.put(stack.UTF8("*." + extension));
                }

                patterns.flip();
                description = withoutQuotes(filterName);
            }

            return save
                    ? TinyFileDialogs.tinyfd_saveFileDialog(withoutQuotes(title), path, patterns, description)
                    : TinyFileDialogs.tinyfd_openFileDialog(withoutQuotes(title), path, patterns, description, false);
        }
    }

    private static String withoutQuotes(String text) {
        return text.replaceAll("[\"'`]", "");
    }
}
//?}
