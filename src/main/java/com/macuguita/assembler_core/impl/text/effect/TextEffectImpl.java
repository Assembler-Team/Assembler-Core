package com.macuguita.assembler_core.impl.text.effect;

import java.util.List;

import com.macuguita.assembler_core.api.text.TextEffect;
import com.macuguita.assembler_core.impl.AssemblerCoreConstants;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.ApiStatus;

// Only the name of a shader file, never GLSL, as styles also come from servers and commands
@ApiStatus.Internal
public record TextEffectImpl(ResourceLocation id) implements TextEffect {
    // Where a serialized style keeps its effects
    public static final String KEY = AssemblerCoreConstants.MOD_ID + ":effects";
    // Each combination is a shader of its own, so styles from outside cannot ask for any number
    private static final int MAX_SERIALIZED = 8;

    private static final Codec<TextEffect> CODEC =
            ResourceLocation.CODEC.xmap(TextEffectImpl::create, TextEffect::id);
    public static final Codec<List<TextEffect>> LIST_CODEC = CODEC.listOf().flatXmap(
            TextEffectImpl::checkCount, TextEffectImpl::checkCount);

    public static TextEffect create(ResourceLocation id) {
        return new TextEffectImpl(id);
    }

    public static TextEffect builtin(String name) {
        return create(ResourceLocation.fromNamespaceAndPath(AssemblerCoreConstants.MOD_ID, name));
    }

    private static DataResult<List<TextEffect>> checkCount(List<TextEffect> effects) {
        return effects.size() <= MAX_SERIALIZED
                ? DataResult.success(effects)
                : DataResult.error(() -> "More than " + MAX_SERIALIZED + " text effects");
    }
}
