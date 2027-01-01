package com.macuguita.assembler_core.impl.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import com.macuguita.assembler_core.api.config.ConfigName;
import com.macuguita.assembler_core.api.config.ConfigRange;
import com.macuguita.assembler_core.impl.config.toml.TomlParser;
import com.macuguita.assembler_core.impl.config.toml.TomlWriter;
import com.macuguita.assembler_core.impl.config.toml.TomlException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class ConfigValuesTest {
    private final ConfigCategory schema = ConfigSchema.of(new TestConfig());
    private final List<String> warnings = new ArrayList<>();

    private void read(TestConfig config, String document) throws TomlException {
        ConfigValues.read(schema, config, TomlParser.parse(document), warnings::add);
    }

    @Test
    void valuesSurviveARoundTrip() throws TomlException {
        TestConfig config = new TestConfig();
        config.count = 9;
        config.text = "other";
        config.sub.modes.clear();

        read(config, TomlWriter.write(ConfigValues.write(schema, new TestConfig())));

        TestConfig expected = new TestConfig();
        assertEquals(expected.count, config.count);
        assertEquals(expected.big, config.big);
        assertEquals(expected.ratio, config.ratio);
        assertEquals(expected.huge, config.huge);
        assertEquals(expected.text, config.text);
        assertEquals(expected.sub.color, config.sub.color);
        assertEquals(expected.sub.modes, config.sub.modes);
        assertEquals(List.of(), warnings);
    }

    @Test
    void badValuesKeepTheDefault() throws TomlException {
        TestConfig config = new TestConfig();

        read(config, "enabled = 3\ncount = 99\nratio = 2\nmode = \"a\"\nbig = 1.5\n"
                + "sub = { color = \"nope\", modes = [\"B\", \"Z\"] }");

        assertTrue(config.enabled);
        assertEquals(10, config.count, "clamped to the range");
        assertEquals(2F, config.ratio);
        assertEquals(TestConfig.Mode.A, config.mode);
        assertEquals(1L << 40, config.big);
        assertEquals(0x102030, config.sub.color);
        assertEquals(List.of(TestConfig.Mode.B), config.sub.modes);
        assertEquals(5, warnings.size(), warnings::toString);
    }

    @Test
    void theDefaultIsWrittenRightAboveTheValue() {
        TestConfig config = new TestConfig();
        config.count = 7;

        String written = TomlWriter.write(ConfigValues.write(schema, config));

        assertTrue(written.contains("# Range: 1 to 10\n# Default: 5\ncount = 7\n"), written);
    }

    @Test
    void namesReplaceThoseOfTheFieldsInTheFile() throws TomlException {
        ConfigCategory named = ConfigSchema.of(new Named());

        String written = TomlWriter.write(ConfigValues.write(named, new Named()));

        assertTrue(written.contains("\nnotice-distance = 16\n"), written);
        assertTrue(written.contains("[\"look.and feel\"]\n"), written);

        Named config = new Named();
        ConfigValues.read(named, config, TomlParser.parse(
                "notice-distance = 3\n[\"look.and feel\"]\nbig-text = 1\nbigText = true"), warnings::add);

        assertEquals(3, config.noticeDistance);
        assertEquals(List.of("'look.and feel.big-text' is not a valid value: 1"), warnings);
        assertFalse(config.look.bigText, "the name of the field is not read");
        assertEquals(List.of("noticeDistance", "look"), named.children().stream().map(ConfigNode::path).toList());
    }

    static Stream<Object> unsupportedConfigs() {
        return Stream.of(new FinalField(), new NullDefault(), new RecordField(), new MapField(), new TextRange(),
                new ContainsItself(2), new BlankName(), new SameName());
    }

    @ParameterizedTest
    @MethodSource("unsupportedConfigs")
    void rejectsUnsupportedSettings(Object config) {
        assertThrows(IllegalArgumentException.class, () -> ConfigSchema.of(config));
    }

    record Point(int x) {}

    static class FinalField {
        final int value = 1;
    }

    static class NullDefault {
        String value;
    }

    static class RecordField {
        Point point = new Point(1);
    }

    static class MapField {
        Map<String, Integer> values = new HashMap<>();
    }

    static class TextRange {
        @ConfigRange(min = 0, max = 1)
        String value = "";
    }

    static class ContainsItself {
        ContainsItself child;
        int value;

        ContainsItself(int depth) {
            if (depth > 0) child = new ContainsItself(depth - 1);
        }
    }

    static class Named {
        @ConfigName("notice-distance")
        int noticeDistance = 16;

        @ConfigName("look.and feel")
        Look look = new Look();

        static class Look {
            @ConfigName("big-text")
            boolean bigText = false;
        }
    }

    static class BlankName {
        @ConfigName(" ")
        int value = 1;
    }

    static class SameName {
        int value = 1;

        @ConfigName("value")
        int other = 2;
    }
}
