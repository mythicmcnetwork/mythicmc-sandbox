package com.mythicmc.sandboxmc.sound;

/**
 * The 25 note-block semitones (F#3 pitch 0.5 to F#5 pitch 2.0); step {@code i} plays at {@code 2^((i-12)/12)}, the
 * vanilla mapping.
 */
public final class Notes {

    public static final String[] NAMES = {
            "F#3", "G3", "G#3", "A3", "A#3", "B3", "C4", "C#4", "D4", "D#4", "E4", "F4", "F#4",
            "G4", "G#4", "A4", "A#4", "B4", "C5", "C#5", "D5", "D#5", "E5", "F5", "F#5"};

    public static final int COUNT = NAMES.length;

    private Notes() {
    }

    public static float pitchFor(int index) {
        int i = Math.max(0, Math.min(COUNT - 1, index));
        return (float) Math.pow(2.0, (i - 12) / 12.0);
    }

    public static int nearestIndex(float pitch) {
        double raw = 12.0 * (Math.log(pitch) / Math.log(2.0)) + 12.0;
        int i = (int) Math.round(raw);
        return Math.max(0, Math.min(COUNT - 1, i));
    }

    public static String nameFor(float pitch) {
        return NAMES[nearestIndex(pitch)];
    }
}
