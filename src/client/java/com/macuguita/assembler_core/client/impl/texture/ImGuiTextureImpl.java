package com.macuguita.assembler_core.client.impl.texture;

import com.macuguita.assembler_core.client.api.render.ImGuiTexture;
import org.jetbrains.annotations.ApiStatus;

@ApiStatus.Internal
public record ImGuiTextureImpl(long textureId, float u0, float v0, float u1, float v1) implements ImGuiTexture {}
