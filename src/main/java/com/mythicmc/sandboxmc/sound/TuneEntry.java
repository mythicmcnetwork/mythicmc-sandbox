package com.mythicmc.sandboxmc.sound;

/** A named, pickable tune (saved preset or built-in starter); {@link #tune()} is a ready-to-use copy. */
public record TuneEntry(String name, Tune tune) {
}
