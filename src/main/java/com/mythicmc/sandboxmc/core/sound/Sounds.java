package com.mythicmc.sandboxmc.core.sound;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;

/** The refusal cue (the punched-bee buzz). Only a failure plays it, or it stops meaning "no". */
public final class Sounds {

    private static final Sound FAILURE = Sound.sound(Key.key("entity.bee.hurt"), Sound.Source.PLAYER, 1f, 1f);

    private Sounds() {
    }

    public static void failure(Audience to) {
        to.playSound(FAILURE);
    }
}
