package com.mythicmc.sandboxmc.sound;

import java.util.ArrayList;
import java.util.List;

/**
 * A composed tune: an ordered list of {@link TuneStep}s, stored inline on a {@code play_tune} action so it never
 * depends on a lookup. {@link TunePlayer} plays it.
 */
public final class Tune {

    public final List<TuneStep> steps = new ArrayList<>();

    public Tune() {
    }

    public Tune(List<TuneStep> steps) {
        if (steps != null) {
            for (TuneStep step : steps) {
                if (step != null) {
                    this.steps.add(step.copy());
                }
            }
        }
    }

    public boolean isEmpty() {
        return steps.isEmpty();
    }

    public int size() {
        return steps.size();
    }

    /** Total length in ticks (sum of every delay), used for the studio's read-out. */
    public int durationTicks() {
        int total = 0;
        for (TuneStep step : steps) {
            total += Math.max(0, step.delay);
        }
        return total;
    }

    public Tune copy() {
        return new Tune(steps);
    }
}
