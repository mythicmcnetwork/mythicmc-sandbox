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

    public Pattern() {
    }

    /** A starter pattern that already sounds like something: four channels, a beat on the first two. */
    public static Pattern starter() {
        Pattern pattern = new Pattern();
        PatternChannel kick = new PatternChannel("minecraft:block.note_block.bass", 0);
        PatternChannel snare = new PatternChannel("minecraft:block.note_block.snare", 12);
        PatternChannel hat = new PatternChannel("minecraft:block.note_block.hat", 18);
        PatternChannel lead = new PatternChannel("minecraft:block.note_block.harp", 15);
        for (int i = 0; i < pattern.steps; i += 4) {
            kick.on[i] = true;
        }
        for (int i = 4; i < pattern.steps; i += 8) {
            snare.on[i] = true;
        }
        for (int i = 2; i < pattern.steps; i += 4) {
            hat.on[i] = true;
        }
        lead.on[0] = true;
        lead.on[6] = true;
        pattern.channels.add(kick);
        pattern.channels.add(snare);
        pattern.channels.add(hat);
        pattern.channels.add(lead);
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
        List<PatternChannel> hits = new ArrayList<>(channels.size());
        for (PatternChannel channel : channels) {
            if (!channel.muted && channel.on(step)) {
                hits.add(channel);
            }
        }
        return hits;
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
        for (PatternChannel channel : channels) {
            copy.channels.add(channel.copy());
        }
        return copy;
    }
}
