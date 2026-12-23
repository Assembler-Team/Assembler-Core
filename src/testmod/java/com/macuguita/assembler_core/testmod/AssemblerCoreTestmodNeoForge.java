package com.macuguita.assembler_core.testmod;

//? if neoforge {
/*import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = "assembler_core_testmod", dist = Dist.CLIENT)
public class AssemblerCoreTestmodNeoForge {
    public AssemblerCoreTestmodNeoForge(IEventBus modEventBus) {
        DemoConfig.register(FMLPaths.CONFIGDIR.get());
        modEventBus.addListener(RegisterKeyMappingsEvent.class, event -> event.register(DemoKey.KEY_MAPPING));
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> DemoKey.tick(Minecraft.getInstance()));
        DemoHud.register();
        ScreenDebugWindow.register();
    }
}
*///?}
