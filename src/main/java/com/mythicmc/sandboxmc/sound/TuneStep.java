package com.mythicmc.sandboxmc.sound;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;

import java.util.Locale;

/**
 * One note in a {@link Tune}: sound key, mixer category, volume, pitch and delay in ticks before the next note. Plain
 * mutable fields for {@link TuneActions}. Holds the sound as a key string (any namespaced key, including resource-pack
 * sounds), resolved by {@link #toSound()}.
 */
public final class TuneStep {

    public static final String DEFAULT_SOUND = "minecraft:block.note_block.harp";

    public String sound = DEFAULT_SOUND;
    public String source = "master";
    public float volume = 1.0f;            // 0 < v <= 10 (over 1 just carries further)
    public float pitch = 1.0f;             // 0.5 .. 2.0, the client-clamped range
    public int delay = 4;                  // ticks after this note before the next plays (0 = together)

    public TuneStep() {
    }

    public TuneStep(String sound, float volume, float pitch, int delay) {
        this.sound = sound;
        this.volume = volume;
        this.pitch = pitch;
        this.delay = delay;
    }

    public Sound toSound() {
        String key = (sound == null || sound.isBlank()) ? DEFAULT_SOUND : sound.trim();
        return Sound.sound(Key.key(key), sourceEnum(), volume, pitch);
    }

    /** The {@link Sound.Source} mixer category this note plays on, defaulting to MASTER on a bad value. */
    public Sound.Source sourceEnum() {
        if (source == null || source.isBlank()) {
            return Sound.Source.MASTER;
        }
        try {
            return Sound.Source.valueOf(source.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return Sound.Source.MASTER;
        }
    }

    public TuneStep copy() {
        TuneStep c = new TuneStep(sound, volume, pitch, delay);
        c.source = source;
        return c;
    }
}
