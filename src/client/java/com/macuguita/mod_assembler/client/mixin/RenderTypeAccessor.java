package com.macuguita.mod_assembler.client.mixin;

//? if >=26.1 {
/*import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(RenderType.class)
public interface RenderTypeAccessor {
    @Invoker("create")
    static RenderType mod_assembler$create(String name, RenderSetup setup) {
        throw new AssertionError("Implemented by a mixin");
    }
}
*///?}
