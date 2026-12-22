package com.macuguita.assembler_core.impl.forge;

//? if forge {
/*import com.macuguita.assembler_core.client.impl.forge.ForgeConfigScreens;
import com.macuguita.assembler_core.impl.AssemblerCoreConstants;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.jetbrains.annotations.ApiStatus;

@ApiStatus.Internal
@Mod(AssemblerCoreConstants.MOD_ID)
public final class AssemblerCoreForge {
    // Releases of Forge 47 before the constructor was given the context only have get()
    @SuppressWarnings("removal")
    public AssemblerCoreForge() {
        // Forge constructs mods on a server too, where the client classes must not be touched
        if (FMLEnvironment.dist != Dist.CLIENT) return;

        // By then the other mods have registered their configs, and any screens of their own
        FMLJavaModLoadingContext.get().getModEventBus().addListener(
                (FMLLoadCompleteEvent event) -> event.enqueueWork(ForgeConfigScreens::register));
    }
}
*///?}
