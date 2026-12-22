package com.macuguita.assembler_core.client.api.render;

import java.util.Objects;

import com.macuguita.assembler_core.client.api.ImGuiHudEvents;
import com.macuguita.assembler_core.client.api.ImGuiScreen;
import com.macuguita.assembler_core.client.impl.render.ImGuiEntityViewImpl;
import com.macuguita.imgui.ImDrawList;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Contract;

/**
 * Shows an entity with Dear ImGui the way Minecraft's inventory shows the player, with its equipment, pose and
 * animations.
 *
 * <p>Usage, inside {@link ImGuiScreen#renderImGui()} or {@link ImGuiHudEvents#RENDER}, every frame:
 * <pre>
 * 1. ImGuiEntityView view = ImGuiEntityView.of(entity)
 * 2. to have it watch the mouse: view = view.lookingAt(ImGui.getMousePosX(), ImGui.getMousePosY())
 * 3. show it: view.image(width, height), or view.draw(drawList, x, y, width, height)
 * </pre>
 *
 * <p>Instances are immutable and cheap: every method that changes something returns a copy. The entity is captured the
 * moment it is shown, so it can be changed for the picture only, for example by swapping its equipment and putting it
 * back right after. Whatever reaches past the given area is cut off.
 *
 * <p>Showing must happen on the render thread, inside an ImGui frame, while a world is loaded.
 */
@ApiStatus.NonExtendable
public interface ImGuiEntityView {
    /**
     * Creates a view of an entity facing the viewer, sized to fit the area it is shown in.
     *
     * @param entity the entity
     * @return the view
     */
    @Contract(value = "_ -> new", pure = true)
    static ImGuiEntityView of(Entity entity) {
        Objects.requireNonNull(entity, "entity");

        return ImGuiEntityViewImpl.of(entity);
    }

    /**
     * Sets a fixed size instead of fitting the entity into the area.
     *
     * @param size the length of one block in ImGui coordinates
     * @return a copy at that size
     * @throws IllegalArgumentException if the size is not positive
     */
    @Contract(value = "_ -> new", pure = true)
    ImGuiEntityView withBlockSize(float size);

    /**
     * Makes the entity larger or smaller than {@linkplain #withBlockSize its size} would make it.
     *
     * @param zoom the factor, 1 leaving the size as it is
     * @return a zoomed copy
     * @throws IllegalArgumentException if the factor is not positive
     */
    @Contract(value = "_ -> new", pure = true)
    ImGuiEntityView withZoom(float zoom);

    /**
     * Moves the entity from the middle of the area.
     *
     * @param x how far to the right, in ImGui coordinates
     * @param y how far down, in ImGui coordinates
     * @return a moved copy
     */
    @Contract(value = "_, _ -> new", pure = true)
    ImGuiEntityView withOffset(float x, float y);

    /**
     * Turns the entity around its vertical axis.
     *
     * @param degrees the angle, 0 facing the viewer
     * @return a turned copy
     */
    @Contract(value = "_ -> new", pure = true)
    ImGuiEntityView withYaw(float degrees);

    /**
     * Turns a living entity's body and head towards a point, as the player in the inventory follows the mouse.
     *
     * @param screenX the horizontal screen coordinate of the point
     * @param screenY the vertical screen coordinate of the point
     * @return a copy looking at the point
     */
    @Contract(value = "_, _ -> new", pure = true)
    ImGuiEntityView lookingAt(float screenX, float screenY);

    /**
     * Sets the opacity of the picture.
     *
     * @param alpha the opacity, from 0 to 1
     * @return a copy with that opacity
     * @throws IllegalArgumentException if the opacity is out of range
     */
    @Contract(value = "_ -> new", pure = true)
    ImGuiEntityView withAlpha(float alpha);

    /**
     * Submits a widget showing the entity.
     *
     * @param width the width in ImGui coordinates
     * @param height the height in ImGui coordinates
     * @throws IllegalArgumentException if the width or height is not positive
     * @throws IllegalStateException if called outside an ImGui frame
     */
    void image(float width, float height);

    /**
     * Adds the entity to a draw list, without submitting a widget.
     *
     * @param drawList the draw list to add to
     * @param x the left edge of the area in screen coordinates
     * @param y the top edge of the area in screen coordinates
     * @param width the width of the area in ImGui coordinates
     * @param height the height of the area in ImGui coordinates
     * @throws IllegalArgumentException if the width or height is not positive
     * @throws IllegalStateException if called outside an ImGui frame
     */
    @Contract(mutates = "param1")
    void draw(ImDrawList drawList, float x, float y, float width, float height);
}
