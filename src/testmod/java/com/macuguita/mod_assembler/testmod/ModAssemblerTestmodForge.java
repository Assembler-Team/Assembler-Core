package com.macuguita.mod_assembler.testmod;

//? if forge {
/*import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod("mod_assembler_testmod")
public class ModAssemblerTestmodForge {
    @Mod.EventBusSubscriber(modid = "mod_assembler_testmod", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    static final class ModBusEvents {
        private ModBusEvents() {}

        @SubscribeEvent
        static void registerKeyMappings(RegisterKeyMappingsEvent event) {
            event.register(ImGuiDemoKey.KEY_MAPPING);
            ImGuiDemoHud.register();
            ImGuiDemoScreenDebug.register();
        }
    }

    @Mod.EventBusSubscriber(modid = "mod_assembler_testmod", value = Dist.CLIENT)
    static final class GameBusEvents {
        private GameBusEvents() {}

        @SubscribeEvent
        static void clientTick(TickEvent.ClientTickEvent event) {
            if (event.phase == TickEvent.Phase.END) ImGuiDemoKey.tick(Minecraft.getInstance());
        }
    }
}
*///?}
