package com.macuguita.mod_assembler.testmod;

//? if neoforge {
/*import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = "mod_assembler_testmod", dist = Dist.CLIENT)
public class ModAssemblerTestmodNeoForge {
    public ModAssemblerTestmodNeoForge(IEventBus modEventBus) {
        modEventBus.addListener(RegisterKeyMappingsEvent.class, event -> event.register(ImGuiDemoKey.KEY_MAPPING));
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> ImGuiDemoKey.tick(Minecraft.getInstance()));
        ImGuiDemoHud.register();
        ImGuiDemoScreenDebug.register();
    }
}
*///?}
