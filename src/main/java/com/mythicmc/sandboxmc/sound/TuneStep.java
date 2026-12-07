package com.mythicmc.sandboxmc.sound;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;

import java.util.Locale;

/**
 * One note in a {@link Tune}: sound key (any namespaced key, including resource-pack sounds), mixer category, volume,
 * pitch, and the delay in ticks before the next note.
 */
public final class TuneStep {

    public static final String DEFAULT_SOUND = "minecraft:block.note_block.harp";

    public String sound = DEFAULT_SOUND;
    public String source = "master";
    /** 0 < v <= 10; over 1 just carries further. */
    public float volume = 1.0f;
    /** 0.5 .. 2.0, the client-clamped range. */
    public float pitch = 1.0f;
    /** Ticks after this note before the next plays; 0 plays them together. */
    public int delay = 4;

    public TuneStep() {
    }

    public TuneStep(String sound, float volume, float pitch, int delay) {
        this.sound = sound;
        this.volume = volume;
        this.pitch = pitch;
        this.delay = delay;
    }

    public Sound toSound() {
        return Sound.sound(Key.key(sound == null || sound.isBlank() ? DEFAULT_SOUND : sound.trim()), sourceEnum(), volume, pitch);
    }

    /** The mixer category this note plays on; MASTER for an unknown name. */
    public Sound.Source sourceEnum() {
        String name = source == null ? "" : source.trim().toUpperCase(Locale.ROOT);
        for (Sound.Source candidate : Sound.Source.values()) {
            if (candidate.name().equals(name)) {
                return candidate;
            }
        }
        return Sound.Source.MASTER;
    }

    public TuneStep copy() {
        TuneStep copy = new TuneStep(sound, volume, pitch, delay);
        copy.source = source;
        return copy;
    }
}
