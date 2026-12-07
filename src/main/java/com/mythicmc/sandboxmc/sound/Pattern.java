package com.mythicmc.sandboxmc.sound;

import java.util.ArrayList;
import java.util.List;

/**
 * A step pattern: the Music Studio's grid of channels against steps. An authoring model only: {@link #compile()} produces an
 * ordinary {@link Tune}, so nothing downstream knows the sequencer exists. The grid is stored beside the compiled notes
 * ({@link PatternCodec}); a tune with no stored grid cannot be un-compiled (several grids give the same notes), so it opens in the note editor.
 *
 * <h2>Timing</h2>
 * A step is a sixteenth note. A tick is 1/20 s and nothing schedules between ticks, so the step length is rounded to whole ticks and
 * the real tempo is the nearest a tick grid can hold; {@link #actualBpm()} reports it.
 */
public final class Pattern {

    public static final int MAX_CHANNELS = 4;
    public static final int PAGE = 8;
    public static final int MIN_STEPS = PAGE;
    public static final int MAX_STEPS = 32;
    public static final int MIN_BPM = 40;
    public static final int MAX_BPM = 300;
    public static final int STEPS_PER_BEAT = 4;

    public int bpm = 120;
    public int steps = 16;
    public final List<PatternChannel> channels = new ArrayList<>();

    /** A starter pattern that already sounds like something: a beat on kick, snare and hat, two lead notes. */
    public static Pattern starter() {
        Pattern pattern = blank();
        pattern.channels.getLast().note = 15;
        for (int i = 0; i < pattern.steps; i++) {
            pattern.channels.get(0).on[i] = i % 4 == 0;
            pattern.channels.get(1).on[i] = i % 8 == 4;
            pattern.channels.get(2).on[i] = i % 4 == 2;
        }
        pattern.channels.get(3).on[0] = true;
        pattern.channels.get(3).on[6] = true;
        return pattern;
    }

    public static Pattern blank() {
        Pattern pattern = new Pattern();
        pattern.channels.add(new PatternChannel("minecraft:block.note_block.bass", 0));
        pattern.channels.add(new PatternChannel("minecraft:block.note_block.snare", 12));
        pattern.channels.add(new PatternChannel("minecraft:block.note_block.hat", 18));
        pattern.channels.add(new PatternChannel(TuneStep.DEFAULT_SOUND, 12));
        return pattern;
    }

    /** Whole ticks per step, never zero: two notes in the same tick would be one note. */
    public int stepTicks() {
        double ticks = 1200.0 / ((double) bpm * STEPS_PER_BEAT);
        return Math.max(1, (int) Math.round(ticks));
    }

    /** The tempo the tick grid can actually hold, which may differ from the one asked for. */
    public int actualBpm() {
        return (int) Math.round(1200.0 / (stepTicks() * (double) STEPS_PER_BEAT));
    }

    public int pages() {
        return Math.max(1, (steps + PAGE - 1) / PAGE);
    }

    public int lengthTicks() {
        return steps * stepTicks();
    }

    public boolean isEmpty() {
        return channels.stream().noneMatch(c -> !c.muted && c.hits(steps) > 0);
    }

    public List<PatternChannel> at(int step) {
        return channels.stream().filter(channel -> !channel.muted && channel.on(step)).toList();
    }

    /**
     * The grid as a {@link Tune}. A {@link TuneStep}'s delay is the gap before the NEXT note, so the wait for a silent column lands on the
     * last note that sounded, and notes sharing a column get delay zero (a chord). Trailing silence is dropped.
     */
    public Tune compile() {
        Tune tune = new Tune();
        int ticks = stepTicks();
        int gap = 0;

        for (int step = 0; step < steps; step++) {
            List<PatternChannel> hits = at(step);
            if (hits.isEmpty()) {
                gap += ticks;
                continue;
            }
            for (int i = 0; i < hits.size(); i++) {
                if (!tune.steps.isEmpty()) {
                    // The first note of a column owes the wait since the last sounding one; later notes in the column
                    // play with it.
                    tune.steps.getLast().delay = i == 0 ? gap : 0;
                }
                tune.steps.add(hits.get(i).toStep());
            }
            gap = ticks;
        }
        if (!tune.steps.isEmpty()) {
            tune.steps.getLast().delay = 0;
        }
        return tune;
    }

    public Pattern copy() {
        Pattern copy = new Pattern();
        copy.bpm = bpm;
        copy.steps = steps;
        channels.forEach(channel -> copy.channels.add(channel.copy()));
        return copy;
    }
}
