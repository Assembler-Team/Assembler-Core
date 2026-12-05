package com.macuguita.mod_assembler.testmod;

//? if fabric {
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
//? if >=26.1 {
/*import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
*///?} else {
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
//?}

public class ModAssemblerTestmodFabric implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        //? if >=26.1 {
        /*KeyMappingHelper.registerKeyMapping(ImGuiDemoKey.KEY_MAPPING);
        *///?} else {
        KeyBindingHelper.registerKeyBinding(ImGuiDemoKey.KEY_MAPPING);
        //?}
        ClientTickEvents.END_CLIENT_TICK.register(ImGuiDemoKey::tick);
        ImGuiDemoHud.register();
        ImGuiDemoScreenDebug.register();
    }
}
//?}
