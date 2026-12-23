package com.macuguita.assembler_core.client.impl.widget;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import com.macuguita.assembler_core.client.api.anim.Easing;
import com.macuguita.assembler_core.client.impl.Checks;
import com.macuguita.imgui.internal.ImGui;
import org.jetbrains.annotations.ApiStatus;

/**
 * Short eased transitions of widgets between two states, such as a toggle's switch, kept per ImGui identifier. A widget
 * seen for the first time starts where it is, so that nothing moves when a screen opens.
 */
@ApiStatus.Internal
final class WidgetMotion {
    private static final int LIFETIME = 600;
    private static final Map<Integer, Motion> MOTIONS = new HashMap<>();
    private static int lastPrune;

    private WidgetMotion() {}

    /**
     * Moves the widget's value toward its target along an easing, and returns it.
     *
     * @param id the ImGui identifier of the widget
     * @param target where the value goes, from 0 to 1
     * @param duration how long a whole move takes, in seconds
     * @param easing the shape of the move
     * @return the value to show, from 0 to 1
     */
    static float toward(int id, float target, float duration, Easing easing) {
        Checks.requirePositive(duration, "Duration");
        Objects.requireNonNull(easing, "easing");

        int frame = ImGui.getFrameCount();
        prune(frame);
        Motion motion = MOTIONS.get(id);

        if (motion == null) {
            motion = new Motion(target);
            MOTIONS.put(id, motion);
        } else if (motion.lastFrame != frame) {
            if (motion.target != target) {
                // Restarts from where it is shown, so turning back mid-way does not jump
                motion.from = motion.value;
                motion.target = target;
                motion.elapsed = 0.0F;
            }

            motion.elapsed = Math.min(duration, motion.elapsed + Math.max(0.0F, ImGui.getIO().getDeltaTime()));
            float progress = Math.min(1.0F, motion.elapsed / duration);
            motion.value = motion.from + (motion.target - motion.from) * easing.apply(progress);
        }

        motion.lastFrame = frame;

        return motion.value;
    }

    // Forgets the widgets that have not been drawn for a while
    private static void prune(int frame) {
        if (frame - lastPrune < LIFETIME) return;

        lastPrune = frame;
        MOTIONS.values().removeIf(motion -> frame - motion.lastFrame > LIFETIME);
    }

    private static final class Motion {
        private float from;
        private float target;
        private float value;
        private float elapsed;
        private int lastFrame = -1;

        private Motion(float value) {
            this.from = value;
            this.target = value;
            this.value = value;
        }
    }
}
