package com.mythicmc.sandboxmc.build.support;

public final class WordUtilsK {
    private WordUtilsK() {}

    // 1 -> "1st", 2 -> "2nd", 11 -> "11th".
    public static String ordinal(int value) {
        int mod100 = Math.abs(value) % 100;
        int mod10 = mod100 % 10;
        String suffix;
        if (mod100 >= 11 && mod100 <= 13) {
            suffix = "th";
        } else {
            suffix = switch (mod10) {
                case 1 -> "st";
                case 2 -> "nd";
                case 3 -> "rd";
                default -> "th";
            };
        }
        return value + suffix;
    }

    public static <T extends Enum<T>> String enumName(T enumEntry) {
        String lower = enumEntry.name().toLowerCase().replace("_", " ");
        StringBuilder sb = new StringBuilder(lower.length());
        boolean capNext = true;
        for (int i = 0; i < lower.length(); i++) {
            char c = lower.charAt(i);
            if (Character.isWhitespace(c)) {
                capNext = true;
                sb.append(c);
            } else {
                sb.append(capNext ? Character.toUpperCase(c) : c);
                capNext = false;
            }
        }
        return sb.toString();
    }
}
