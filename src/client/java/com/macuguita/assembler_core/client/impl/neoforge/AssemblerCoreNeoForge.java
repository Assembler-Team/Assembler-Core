package com.macuguita.assembler_core.client.impl.neoforge;

//? if neoforge {
/*import com.macuguita.assembler_core.client.impl.config.ConfigScreen;
import com.macuguita.assembler_core.impl.AssemblerCoreConstants;
import com.macuguita.assembler_core.impl.config.ConfigRegistry;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import org.jetbrains.annotations.ApiStatus;

@ApiStatus.Internal
@Mod(value = AssemblerCoreConstants.MOD_ID, dist = Dist.CLIENT)
public final class AssemblerCoreNeoForge {
    public AssemblerCoreNeoForge(IEventBus modEventBus) {
        // By then the other mods have registered their configs, and any screens of their own
        modEventBus.addListener(FMLLoadCompleteEvent.class,
                event -> event.enqueueWork(() -> ConfigRegistry.forEachModId(AssemblerCoreNeoForge::addConfigScreen)));
    }

    private static void addConfigScreen(String modId) {
        ModList.get().getModContainerById(modId).ifPresent(container -> {
            if (container.getCustomExtension(IConfigScreenFactory.class).isPresent()) return;

            container.registerExtensionPoint(IConfigScreenFactory.class,
                    (IConfigScreenFactory) (mod, parent) -> new ConfigScreen(parent, modId, ConfigRegistry.of(modId)));
        });
    }
}
*///?}
