package com.mythicmc.sandboxmc.sound;

import com.mythicmc.sandboxmc.text.Strings;

import java.util.ArrayList;
import java.util.List;
import net.minestom.server.entity.Player;

/**
 * Small built-in tunes so the Sound Studio is never blank: {@link #chime()} seeds a new tune, {@link #starters()} are
 * offered in the chooser. Built from note-block instruments so they match {@link NotePicker}.
 */
public final class SoundCatalog {

    private static final String HARP = "minecraft:block.note_block.harp";
    private static final String BELL = "minecraft:block.note_block.bell";
    private static final String CHIME = "minecraft:block.note_block.chime";
    private static final String PLING = "minecraft:block.note_block.pling";
    private static final String BASS = "minecraft:block.note_block.bass";

    private SoundCatalog() {
    }

    /** A gentle rising C-major arpeggio (C4 E4 G4 C5) - the default seed for a new tune. */
    public static Tune chime() {
        Tune tune = new Tune();
        tune.steps.add(note(HARP, 6, 4));
        tune.steps.add(note(HARP, 10, 4));
        tune.steps.add(note(HARP, 13, 4));
        tune.steps.add(note(BELL, 18, 0));
        return tune;
    }

    public static List<TuneEntry> starters() {
        return starters(null);
    }

    public static List<TuneEntry> starters(Player player) {
        List<TuneEntry> out = new ArrayList<>();
        out.add(new TuneEntry(Strings.text(player, "sound.catalog.tune.chime"), chime()));
        out.add(new TuneEntry(Strings.text(player, "sound.catalog.tune.fanfare"), fanfare()));
        out.add(new TuneEntry(Strings.text(player, "sound.catalog.tune.coin"), coin()));
        out.add(new TuneEntry(Strings.text(player, "sound.catalog.tune.level-up"), levelUp()));
        out.add(new TuneEntry(Strings.text(player, "sound.catalog.tune.alert"), alert()));
        return out;
    }

    private static Tune fanfare() {
        Tune tune = new Tune();
        tune.steps.add(note(BELL, 13, 3));
        tune.steps.add(note(BELL, 13, 3));
        tune.steps.add(note(BELL, 13, 3));
        tune.steps.add(note(BELL, 18, 0));
        return tune;
    }

    private static Tune coin() {
        Tune tune = new Tune();
        tune.steps.add(note(PLING, 16, 2));
        tune.steps.add(note(PLING, 23, 0));
        return tune;
    }

    private static Tune levelUp() {
        Tune tune = new Tune();
        tune.steps.add(note(HARP, 6, 3));
        tune.steps.add(note(HARP, 10, 3));
        tune.steps.add(note(HARP, 13, 3));
        tune.steps.add(note(CHIME, 18, 3));
        tune.steps.add(note(CHIME, 22, 0));
        return tune;
    }

    private static Tune alert() {
        Tune tune = new Tune();
        tune.steps.add(note(BASS, 6, 5));
        tune.steps.add(note(BASS, 1, 0));
        return tune;
    }

    private static TuneStep note(String sound, int index, int delay) {
        return new TuneStep(sound, 1.0f, Notes.pitchFor(index), delay);
    }
}
