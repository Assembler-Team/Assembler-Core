package com.macuguita.assembler_core.impl.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;

import com.macuguita.assembler_core.api.config.AssemblerConfigs;
import com.macuguita.assembler_core.api.config.ConfigFile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ConfigBuilderImplTest {
    @TempDir
    Path directory;

    // Registered files are remembered for the whole run, so each test has a mod of its own
    @Test
    void keepsTheFileInTheGivenDirectory() {
        ConfigFile<TestConfig> file = AssemblerConfigs.register(directory, "plain", TestConfig::new);

        assertEquals(directory.resolve("plain.toml"), file.path());
        assertTrue(Files.isRegularFile(file.path()));
    }

    @Test
    void namesAndFoldersShapeThePath() {
        ConfigFile<TestConfig> file = AssemblerConfigs.builder(directory, "named", TestConfig::new)
                .name("hud")
                .folder("shared/named")
                .register();

        assertEquals(directory.resolve("shared/named/named-hud.toml"), file.path());
    }

    @Test
    void rejectsFoldersOutsideTheDirectory() {
        assertThrows(IllegalArgumentException.class,
                () -> AssemblerConfigs.builder(directory, "escape", TestConfig::new).folder("../elsewhere"));
    }

    @Test
    void rejectsASecondFileOfTheSameName() {
        AssemblerConfigs.register(directory, "twice", TestConfig::new);

        assertThrows(IllegalStateException.class,
                () -> AssemblerConfigs.register(directory.resolve("other"), "twice", TestConfig::new));
    }
}
