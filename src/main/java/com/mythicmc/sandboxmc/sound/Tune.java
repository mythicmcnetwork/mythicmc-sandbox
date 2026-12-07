package com.mythicmc.sandboxmc.sound;

import java.util.ArrayList;
import java.util.List;

/** A composed tune: an ordered list of {@link TuneStep}s, stored inline on a {@code play_tune} action. */
public final class Tune {

    public final List<TuneStep> steps = new ArrayList<>();

    public boolean isEmpty() {
        return steps.isEmpty();
    }

    public int size() {
        return steps.size();
    }

    /** Total length in ticks (sum of every delay). */
    public int durationTicks() {
        return steps.stream().mapToInt(step -> Math.max(0, step.delay)).sum();
    }

    public Tune copy() {
        Tune copy = new Tune();
        steps.forEach(step -> copy.steps.add(step.copy()));
        return copy;
    }
}
