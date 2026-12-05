package com.macuguita.mod_assembler.testmod;

//? if forge {
/*import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod("mod_assembler_testmod")
public class ModAssemblerTestmodForge {
    @Mod.EventBusSubscriber(modid = "mod_assembler_testmod", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    static final class ModBusEvents {
        private ModBusEvents() {}

        @SubscribeEvent
        static void clientSetup(FMLClientSetupEvent event) {
            DemoHud.register();
            ScreenDebugWindow.register();
        }

        @SubscribeEvent
        static void registerKeyMappings(RegisterKeyMappingsEvent event) {
            event.register(DemoKey.KEY_MAPPING);
        }
    }

    @Mod.EventBusSubscriber(modid = "mod_assembler_testmod", value = Dist.CLIENT)
    static final class GameBusEvents {
        private GameBusEvents() {}

        @SubscribeEvent
        static void clientTick(TickEvent.ClientTickEvent event) {
            if (event.phase == TickEvent.Phase.END) DemoKey.tick(Minecraft.getInstance());
        }
    }
}
*///?}
