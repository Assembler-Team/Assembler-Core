package com.macuguita.assembler_core.client.impl.forge;

//? if forge {
/*import com.macuguita.assembler_core.client.impl.config.ConfigScreen;
import com.macuguita.assembler_core.impl.config.ConfigRegistry;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.fml.ModList;
import org.jetbrains.annotations.ApiStatus;

@ApiStatus.Internal
public final class ForgeConfigScreens {
    private ForgeConfigScreens() {}

    public static void register() {
        ConfigRegistry.forEachModId(ForgeConfigScreens::addConfigScreen);
    }

    private static void addConfigScreen(String modId) {
        ModList.get().getModContainerById(modId).ifPresent(container -> {
            if (container.getCustomExtension(ConfigScreenHandler.ConfigScreenFactory.class).isPresent()) return;

            container.registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                    () -> new ConfigScreenHandler.ConfigScreenFactory(
                            (minecraft, parent) -> new ConfigScreen(parent, modId, ConfigRegistry.of(modId))));
        });
    }
}
*///?}
