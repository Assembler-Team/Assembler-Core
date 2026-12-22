package com.macuguita.assembler_core.impl.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ConfigFileImplTest {
    @TempDir
    Path directory;

    private ConfigFileImpl<TestConfig> file() {
        return new ConfigFileImpl<>("test", "", directory.resolve("folder/test.toml"), TestConfig::new, List.of());
    }

    @Test
    void createsTheFileAndItsFolder() {
        ConfigFileImpl<TestConfig> file = file();

        file.load();

        assertTrue(Files.isRegularFile(file.path()));
    }

    @Test
    void savedValuesAreLoadedAgain() {
        ConfigFileImpl<TestConfig> saved = file();
        saved.get().count = 3;
        saved.save();

        ConfigFileImpl<TestConfig> loaded = file();
        loaded.load();

        assertEquals(3, loaded.get().count);
    }

    @Test
    void tellsListenersAboutLoadedValues() {
        List<Integer> counts = new ArrayList<>();
        ConfigFileImpl<TestConfig> file = new ConfigFileImpl<>("test", "", directory.resolve("test.toml"),
                TestConfig::new, List.of(config -> counts.add(config.count)));

        file.load();

        assertEquals(List.of(5), counts);
    }

    @Test
    void keepsACopyOfAFileThatIsNotToml() throws IOException {
        ConfigFileImpl<TestConfig> file = file();
        Files.createDirectories(file.path().getParent());
        Files.writeString(file.path(), "count = ");

        file.load();

        assertEquals("count = ", Files.readString(file.path().resolveSibling("test.toml.bak")));
        assertTrue(Files.readString(file.path()).contains("count = 5"));
    }
}
