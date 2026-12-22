package com.macuguita.assembler_core.impl.config.toml;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class TomlParserTest {
    // Tables are compared by their values, so that the two sides can be written as plain maps
    private static Object plain(Object value) {
        if (value instanceof TomlTable table) return plain(table.values());
        if (value instanceof List<?> list) return list.stream().map(TomlParserTest::plain).toList();
        if (value instanceof Map<?, ?> map) {
            return map.entrySet().stream()
                    .collect(Collectors.toMap(Map.Entry::getKey, entry -> plain(entry.getValue())));
        }

        return value;
    }

    private static void assertParses(Map<String, ?> expected, String document) throws TomlException {
        TomlTable table = TomlParser.parse(document);
        assertEquals(expected, plain(table));
        assertEquals(expected, plain(TomlParser.parse(TomlWriter.write(table))), "after writing it out again");
    }

    @Test
    void numbers() throws TomlException {
        assertParses(Map.of("a", 1000L, "b", -17L, "c", 0xDEADBEEFL, "d", 493L, "e", 3L, "f", 5e22, "g",
                        Double.NEGATIVE_INFINITY),
                "a = 1_000\nb = -17\nc = 0xDEAD_beef\nd = 0o755\ne = 0b11\nf = 5e+22\ng = -inf");
    }

    @Test
    void strings() throws TomlException {
        assertParses(Map.of("basic", "x\ty é 😀", "literal", "C:\\path", "multiline", "Roses\nViolets",
                        "continued", "a b", "quotes", "two: \"\""),
                "basic = \"x\\ty \\u00e9 \\U0001F600\"\nliteral = 'C:\\path'\nmultiline = \"\"\"\nRoses\nViolets\"\"\"\n"
                        + "continued = \"\"\"a \\\n    b\"\"\"\nquotes = \"\"\"two: \"\"\"\"\"");
    }

    @Test
    void tablesAndArrays() throws TomlException {
        assertParses(Map.of("a", Map.of("b", Map.of("c", 1L), "d", 2L), "p",
                        List.of(Map.of("n", "x"), Map.of("q", Map.of("r", List.of(1L, List.of(2L, "3"))))),
                        "quoted key", true),
                "\"quoted key\" = true\n[a]\nd = 2\n[a.b]\nc = 1\n[[p]]\nn = \"x\"\n[[p]]\nq = { r = [1, [2, \"3\"]] }");
    }

    @Test
    void datesAndWindowsLineEndings() throws TomlException {
        assertParses(Map.of("t", Map.of("day", LocalDate.of(1979, 5, 27))),
                "# comment\r\n[t] # trailing\r\nday = 1979-05-27\r\n");
    }

    @ParameterizedTest
    @ValueSource(strings = {"a=1\na=2", "[a]\n[a]", "a={x=1}\n[a.y]", "a=[1]\n[[a]]", "a.b=1\n[a]", "a=01", "a=1__0",
            "a=.5", "a=5.", "a=\"x", "a=\"\\q\"", "a={x=1,}", "a=1 b=2", "a=", "=1", "[a", "a=truth", "a=1979-13-01",
            "a=07:32", "a=9223372036854775808", "a=[1,,2]", "# \u0001"})
    void rejectsInvalidDocuments(String document) {
        assertThrows(TomlException.class, () -> TomlParser.parse(document));
    }
}
