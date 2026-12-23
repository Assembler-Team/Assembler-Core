package com.macuguita.assembler_core.testmod;

//? if fabric {
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.loader.api.FabricLoader;

public class AssemblerCoreTestmodFabric implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        DemoConfig.register(FabricLoader.getInstance().getConfigDir());
        KeyBindingHelper.registerKeyBinding(DemoKey.KEY_MAPPING);
        ClientTickEvents.END_CLIENT_TICK.register(DemoKey::tick);
        DemoHud.register();
        ScreenDebugWindow.register();
    }
}
//?}
