package com.mythicmc.sandboxmc.worldgen.gen;

/**
 * Pure static math shared by scatter, noise bank, ore scatter and registry keys, so identical input hashes
 * identically everywhere.
 */
public final class Hashing {

    private Hashing() {
    }

    public static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    public static double unit(long h) {
        return (h >>> 11) * 0x1.0p-53;
    }

    /** Stable across JVM runs (unlike hashCode) and fed through mix so tiny changes scatter widely. */
    public static int hashString(String s) {
        long h = 0xCBF29CE484222325L;
        for (int i = 0; i < s.length(); i++) {
            h = mix(h ^ s.charAt(i));
        }
        return (int) (h ^ (h >>> 32));
    }
}
