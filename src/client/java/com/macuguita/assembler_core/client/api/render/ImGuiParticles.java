package com.macuguita.assembler_core.client.api.render;

import java.util.Objects;
import java.util.Optional;

import com.macuguita.assembler_core.client.api.ImGuiHudEvents;
import com.macuguita.assembler_core.client.api.ImGuiScreen;
import com.macuguita.assembler_core.client.impl.ImGuiBackend;
import com.macuguita.assembler_core.client.impl.texture.ParticleSprites;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Contract;

/**
 * Previews Minecraft particles with Dear ImGui, for example to let the player choose one.
 *
 * <p>Usage, inside {@link ImGuiScreen#renderImGui()} or {@link ImGuiHudEvents#RENDER}:
 * <pre>
 * 1. every frame, ask for the preview of a particle type: ImGuiParticles.texture(id of the particle type)
 * 2. if present, show it like any {@link ImGuiTexture}; otherwise show a placeholder
 * </pre>
 *
 * <p>A preview is the particle's own sprite, animated. It is not a simulation: movement, size and colors that
 * Minecraft's code gives a particle when it spawns are not shown. Particles that are not drawn from sprites of their
 * own, such as block and item particles, have no preview.
 */
public final class ImGuiParticles {
    private static final long FRAME_NANOS = 150_000_000L;
    private static final int PREVIEW_FRAMES = 8;

    private ImGuiParticles() {}

    /**
     * Gets the current frame of a looping animation of a particle.
     *
     * @param particle the identifier of the particle type, such as {@code minecraft:flame}
     * @return the sprite to show now, or empty if the particle has no preview
     * @throws IllegalStateException if called outside an ImGui frame
     */
    @Contract(pure = true)
    public static Optional<ImGuiTexture> texture(ResourceLocation particle) {
        int age = (int) Math.floorMod(System.nanoTime() / FRAME_NANOS, (long) PREVIEW_FRAMES);

        return texture(particle, age, PREVIEW_FRAMES - 1);
    }

    /**
     * Gets the sprite a particle shows at some point of its life, for particles that animate as they age. Use this to
     * control the animation yourself.
     *
     * @param particle the identifier of the particle type
     * @param age how old the particle is, from 0 to {@code lifetime}
     * @param lifetime how old the particle gets, more than 0
     * @return the sprite, or empty if the particle has no preview
     * @throws IllegalArgumentException if the age or lifetime is out of range
     * @throws IllegalStateException if called outside an ImGui frame
     */
    @Contract(pure = true)
    public static Optional<ImGuiTexture> texture(ResourceLocation particle, int age, int lifetime) {
        Objects.requireNonNull(particle, "particle");

        if (lifetime <= 0 || age < 0 || age > lifetime) {
            throw new IllegalArgumentException("Invalid particle age " + age + " of " + lifetime);
        }

        ImGuiBackend.requireFrame();
        Optional<TextureAtlasSprite> sprite = ParticleSprites.get(particle, age, lifetime);

        return sprite.map(ImGuiTextures::of);
    }
}
