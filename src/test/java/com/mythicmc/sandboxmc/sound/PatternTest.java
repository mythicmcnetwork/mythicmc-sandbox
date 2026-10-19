package com.mythicmc.sandboxmc.sound;

import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@link Pattern#compile()}: timing must come out as delays on the right notes, or a pattern plays differently from the grid. */
class PatternTest {

    private static Pattern grid(int steps, int bpm) {
        Pattern pattern = new Pattern();
        pattern.steps = steps;
        pattern.bpm = bpm;
        return pattern;
    }

    private static PatternChannel channel(Pattern pattern, int... on) {
        PatternChannel channel = new PatternChannel("minecraft:block.note_block.harp", 12);
        for (int step : on) {
            channel.on[step] = true;
        }
        pattern.channels.add(channel);
        return channel;
    }

    @Test
    void aNoteOnEveryStepWaitsOneStepBetweenNotes() {
        Pattern pattern = grid(4, 120);
        channel(pattern, 0, 1, 2, 3);

        Tune tune = pattern.compile();
        assertEquals(4, tune.size());
        int step = pattern.stepTicks();
        // The delay is the gap before the NEXT note, so the last note carries none.
        assertEquals(step, tune.steps.get(0).delay);
        assertEquals(step, tune.steps.get(1).delay);
        assertEquals(step, tune.steps.get(2).delay);
        assertEquals(0, tune.steps.get(3).delay);
    }

    @Test
    void silentStepsLandOnTheNoteBeforeThem() {
        Pattern pattern = grid(8, 120);
        channel(pattern, 0, 4);

        Tune tune = pattern.compile();
        assertEquals(2, tune.size());
        assertEquals(4 * pattern.stepTicks(), tune.steps.get(0).delay);
        assertEquals(0, tune.steps.get(1).delay);
    }

    @Test
    void notesSharingAStepAreAChord() {
        Pattern pattern = grid(4, 120);
        channel(pattern, 0).note = 0;
        channel(pattern, 0).note = 4;
        channel(pattern, 0).note = 7;

        Tune tune = pattern.compile();
        assertEquals(3, tune.size());
        assertEquals(0, tune.steps.get(0).delay);
        assertEquals(0, tune.steps.get(1).delay);
        assertEquals(0, tune.steps.get(2).delay);
        assertEquals(Notes.pitchFor(0), tune.steps.get(0).pitch, 0.0001f);
        assertEquals(Notes.pitchFor(7), tune.steps.get(2).pitch, 0.0001f);
    }

    @Test
    void trailingSilenceIsNotPartOfTheTune() {
        Pattern pattern = grid(16, 120);
        channel(pattern, 0);

        Tune tune = pattern.compile();
        assertEquals(1, tune.size());
        // A tune ends when its last note plays. The grid's own length is what a loop would use, and
        // hanging fifteen steps of silence off the last note would delay whatever ran after it.
        assertEquals(0, tune.steps.get(0).delay);
    }

    @Test
    void aMutedChannelKeepsItsStepsAndSoundsNothing() {
        Pattern pattern = grid(4, 120);
        PatternChannel muted = channel(pattern, 0, 1, 2, 3);
        muted.muted = true;

        assertTrue(pattern.compile().isEmpty());
        assertEquals(4, muted.hits(pattern.steps));
    }

    @Test
    void theTempoReportedIsTheTempoPlayed() {
        // 120 BPM in sixteenths is 2.5 ticks a step, and there is no half tick, so it rounds. The
        // studio shows what it will actually play rather than the number that was asked for.
        Pattern pattern = grid(16, 120);
        assertEquals(3, pattern.stepTicks());
        assertEquals(100, pattern.actualBpm());

        Pattern exact = grid(16, 150);
        assertEquals(2, exact.stepTicks());
        assertEquals(150, exact.actualBpm());
    }

    @Test
    void aStepIsNeverZeroTicks() {
        // Past 300 BPM the rounding would reach zero, and two notes in one tick are one note.
        Pattern fast = grid(16, Pattern.MAX_BPM);
        assertTrue(fast.stepTicks() >= 1);
    }

    @Test
    void theGridRoundTripsThroughItsCodec() {
        Pattern pattern = grid(24, 140);
        channel(pattern, 0, 6, 12, 18).note = 3;
        PatternChannel second = channel(pattern, 4, 20);
        second.sound = "minecraft:block.note_block.bell";
        second.muted = true;
        second.volume = 0.5f;

        Pattern back = PatternCodec.fromJson(PatternCodec.toJson(pattern));
        assertEquals(140, back.bpm);
        assertEquals(24, back.steps);
        assertEquals(2, back.channels.size());
        assertEquals(3, back.channels.get(0).note);
        assertTrue(back.channels.get(0).on(18));
        assertEquals("minecraft:block.note_block.bell", back.channels.get(1).sound);
        assertTrue(back.channels.get(1).muted);
        assertEquals(0.5f, back.channels.get(1).volume, 0.0001f);
        assertEquals(pattern.compile().size(), back.compile().size());
    }

    @Test
    void theSavedActionCarriesBothTheNotesAndTheGrid() {
        Pattern pattern = grid(8, 120);
        channel(pattern, 0, 2, 4, 6);

        JsonObject params = new JsonObject();
        PatternCodec.write(params, pattern);

        // The notes are what the engine plays, and they must be there on their own: an older build,
        // or one that never heard of the sequencer, reads this action and plays it correctly.
        assertTrue(params.has("notes"));
        assertEquals(4, TuneActions.fromParams(params).size());
        assertTrue(params.has(PatternCodec.KEY));
        assertNotNull(PatternCodec.read(PatternCodec.toAction(pattern)));
    }

    @Test
    void aTuneWithNoGridReportsNoGridRatherThanGuessingOne() {
        // Written note by note in the other editor. Several grids compile to these same notes, so the
        // studio must not invent one: opening it would rewrite the tune on the next save.
        assertNull(PatternCodec.read(TuneActions.toAction(SoundCatalog.chime())));
    }
}
