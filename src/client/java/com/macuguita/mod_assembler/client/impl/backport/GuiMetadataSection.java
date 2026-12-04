package com.macuguita.mod_assembler.client.impl.backport;

//? if <1.21 {
/*import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.server.packs.metadata.MetadataSectionType;
import org.jetbrains.annotations.ApiStatus;

// Backport of vanilla's net.minecraft.client.resources.metadata.gui.GuiMetadataSection
@ApiStatus.Internal
public record GuiMetadataSection(GuiSpriteScaling scaling) {
    public static final GuiMetadataSection DEFAULT = new GuiMetadataSection(GuiSpriteScaling.DEFAULT);
    public static final Codec<GuiMetadataSection> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            GuiSpriteScaling.CODEC.optionalFieldOf("scaling", GuiSpriteScaling.DEFAULT)
                    .forGetter(GuiMetadataSection::scaling)
    ).apply(instance, GuiMetadataSection::new));
    public static final MetadataSectionType<GuiMetadataSection> TYPE = MetadataSectionType.fromCodec("gui", CODEC);
}
*///?}
