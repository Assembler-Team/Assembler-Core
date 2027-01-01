package com.macuguita.assembler_core.testmod;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import com.macuguita.assembler_core.api.config.AssemblerConfigs;
import com.macuguita.assembler_core.api.config.ConfigColor;
import com.macuguita.assembler_core.api.config.ConfigComment;
import com.macuguita.assembler_core.api.config.ConfigName;
import com.macuguita.assembler_core.api.config.ConfigPicker;
import com.macuguita.assembler_core.api.config.ConfigRange;
import com.macuguita.assembler_core.api.config.ConfigRestartRequired;

/**
 * Every kind of setting the config library has, to try its screen with.
 */
public final class DemoConfig {
    public static final String MOD_ID = "assembler_core_testmod";

    @ConfigComment("Whether villagers wave at you")
    public boolean waving = true;
    @ConfigComment({"How far away they notice you,", "in blocks"})
    @ConfigName("notice-distance")
    @ConfigRange(min = 1, max = 64)
    public int noticeDistance = 16;
    @ConfigRange(min = 0, max = 1)
    public float volume = 0.8F;
    public long seed = 42L;
    public double speed = 1.5;
    public String greeting = "Hello there!";
    public Mood mood = Mood.HAPPY;
    @ConfigColor
    public int nameColor = 0x55FF55;
    @ConfigPicker(ConfigPicker.Type.ITEM)
    public String gift = "minecraft:emerald";
    public List<String> names = new ArrayList<>(List.of("Steve", "Alex"));
    public Sounds sounds = new Sounds();
    @ConfigRestartRequired
    public Advanced advanced = new Advanced();

    public enum Mood {
        HAPPY, GRUMPY, VERY_SLEEPY
    }

    public static final class Sounds {
        @ConfigPicker(ConfigPicker.Type.SOUND)
        public String greeting = "minecraft:entity.villager.yes";
        @ConfigPicker(ConfigPicker.Type.PARTICLE)
        public String particle = "minecraft:happy_villager";
        @ConfigPicker(ConfigPicker.Type.BLOCK)
        public List<String> workstations = new ArrayList<>(List.of("minecraft:lectern"));
    }

    public static final class Advanced {
        @ConfigComment("Print what the villagers think")
        public boolean debugLogging = false;
        @ConfigColor
        public List<Integer> palette = new ArrayList<>(List.of(0xFF5555, 0x5555FF));
    }

    /** Settings of a second file, which shows as a second tab. */
    public static final class Hud {
        public boolean showHud = true;
        @ConfigRange(min = 0, max = 200)
        public int offset = 8;
    }

    public static void register(Path configDirectory) {
        AssemblerConfigs.register(configDirectory, MOD_ID, DemoConfig::new);
        AssemblerConfigs.builder(configDirectory, MOD_ID, Hud::new)
                .name("hud")
                .folder("assembler_core_demo")
                .register();
    }
}
