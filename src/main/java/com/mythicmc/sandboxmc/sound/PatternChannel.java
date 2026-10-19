package com.mythicmc.sandboxmc.sound;

import java.util.Arrays;

/**
 * One row of a {@link Pattern}: an instrument and an on/off flag per step. Every step plays the same note ({@link
 * Notes}); melodies use a channel per note. Plain mutable fields so it round-trips through {@link PatternCodec} and the
 * menu edits it in place.
 */
public final class PatternChannel {

    public String sound = TuneStep.DEFAULT_SOUND;

    public String source = "master";

    /** 0 &lt; v &lt;= 10, the same range a {@link TuneStep} takes. */
    public float volume = 1.0f;

    /** Semitone index into {@link Notes}, 0..24. 12 is F#4. */
    public int note = 12;

    public boolean muted;

    /** One flag per step, sized to {@link Pattern#MAX_STEPS} so growing a pattern keeps what was there. */
    public final boolean[] on = new boolean[Pattern.MAX_STEPS];

    public PatternChannel() {
    }

    public PatternChannel(String sound, int note) {
        this.sound = sound;
        this.note = note;
    }

    public boolean on(int step) {
        return step >= 0 && step < on.length && on[step];
    }

    public void toggle(int step) {
        if (step >= 0 && step < on.length) {
            on[step] = !on[step];
        }
    }

    public int hits(int steps) {
        int n = 0;
        for (int i = 0; i < Math.min(steps, on.length); i++) {
            if (on[i]) {
                n++;
            }
        }
        return n;
    }

    public void clear() {
        Arrays.fill(on, false);
    }

    public TuneStep toStep() {
        TuneStep step = new TuneStep();
        step.sound = sound;
        step.source = source;
        step.volume = volume;
        step.pitch = Notes.pitchFor(note);
        step.delay = 0;
        return step;
    }

    public PatternChannel copy() {
        PatternChannel copy = new PatternChannel(sound, note);
        copy.source = source;
        copy.volume = volume;
        copy.muted = muted;
        System.arraycopy(on, 0, copy.on, 0, on.length);
        return copy;
    }
}
