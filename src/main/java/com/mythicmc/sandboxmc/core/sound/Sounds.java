package com.mythicmc.sandboxmc.core.sound;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;

/**
 * The server's semantic sounds, so an action sounds the same everywhere the way it already reads
 * the same everywhere.
 *
 * <p>{@link #FAILURE} is the refusal cue (the punched-bee buzz), kept here so every refusal shares
 * it rather than each caller picking its own.</p>
 *
 * <p><b>Only a failure plays it.</b> A cue that fires on anything else stops meaning "no", which is
 * the entire value of having one. It is played from {@link com.mythicmc.sandboxmc.core.text.Feedback#fail} and
 * from the command layer's denials, so a refusal that goes through either is already covered and a
 * caller should not play it a second time.</p>
 */
public final class Sounds {

    /** A refusal: no permission, wrong place, bad argument, a server that is not there. */
    public static final Sound FAILURE =
            Sound.sound(Key.key("entity.bee.hurt"), Sound.Source.PLAYER, 1f, 1f);

    /** A player was moved: a warp, a spawn command, a rescue from the void. The WOOSH. */
    public static final Sound TELEPORT =
            Sound.sound(Key.key("entity.enderman.teleport"), Sound.Source.MASTER, 0.6f, 1.2f);

    private Sounds() {
    }

    /**
     * Play the failure cue to whoever this is. Emitterless, so the client plays it flat at the
     * listener rather than from a point in the world, and a non-player audience (the console) simply
     * ignores it.
     */
    public static void failure(Audience to) {
        if (to != null) {
            to.playSound(FAILURE);
        }
    }

    /** Play the teleport cue, for the line that confirms a player was moved. */
    public static void teleport(Audience to) {
        if (to != null) {
            to.playSound(TELEPORT);
        }
    }
}
