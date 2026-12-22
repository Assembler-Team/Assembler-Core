package com.macuguita.assembler_core.impl.config;

import java.util.ArrayList;
import java.util.List;

import com.macuguita.assembler_core.api.config.ConfigColor;
import com.macuguita.assembler_core.api.config.ConfigComment;
import com.macuguita.assembler_core.api.config.ConfigRange;

class TestConfig {
    @ConfigComment({"first", "second"})
    boolean enabled = true;

    @ConfigRange(min = 1, max = 10)
    int count = 5;

    long big = 1L << 40;
    float ratio = 0.1F;
    double huge = 1e300;
    String text = "a\"b\\c\n\u0001é😀";
    Mode mode = Mode.B;
    Sub sub = new Sub();

    enum Mode {
        A, B
    }

    static class Sub {
        @ConfigColor
        int color = 0x102030;

        List<Mode> modes = new ArrayList<>(List.of(Mode.A));
    }
}
