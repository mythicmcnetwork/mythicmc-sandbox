package com.mythicmc.sandboxmc.sound;

import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;

import java.util.List;

/**
 * Small built-in note-block tunes so the Sound Studio is never blank: {@link #chime()} seeds a new tune,
 * {@link #starters} are offered in the chooser.
 */
public final class SoundCatalog {

    private static final String HARP = "minecraft:block.note_block.harp";
    private static final String BELL = "minecraft:block.note_block.bell";
    private static final String CHIME = "minecraft:block.note_block.chime";
    private static final String PLING = "minecraft:block.note_block.pling";
    private static final String BASS = "minecraft:block.note_block.bass";

    private SoundCatalog() {
    }

    /** A gentle rising C-major arpeggio (C4 E4 G4 C5), the default seed for a new tune. */
    public static Tune chime() {
        return tune(HARP, 6, 4, HARP, 10, 4, HARP, 13, 4, BELL, 18, 0);
    }

    public static List<TuneEntry> starters(Player player) {
        return List.of(
                new TuneEntry(Strings.text(player, "sound.catalog.tune.chime"), chime()),
                new TuneEntry(Strings.text(player, "sound.catalog.tune.fanfare"), tune(BELL, 13, 3, BELL, 13, 3, BELL, 13, 3, BELL, 18, 0)),
                new TuneEntry(Strings.text(player, "sound.catalog.tune.coin"), tune(PLING, 16, 2, PLING, 23, 0)),
                new TuneEntry(Strings.text(player, "sound.catalog.tune.level-up"),
                        tune(HARP, 6, 3, HARP, 10, 3, HARP, 13, 3, CHIME, 18, 3, CHIME, 22, 0)),
                new TuneEntry(Strings.text(player, "sound.catalog.tune.alert"), tune(BASS, 6, 5, BASS, 1, 0)));
    }

    /** Notes as (sound, semitone index, delay) triples. */
    private static Tune tune(Object... notes) {
        Tune tune = new Tune();
        for (int i = 0; i < notes.length; i += 3) {
            tune.steps.add(new TuneStep((String) notes[i], 1.0f, Notes.pitchFor((int) notes[i + 1]), (int) notes[i + 2]));
        }
        return tune;
    }
}
