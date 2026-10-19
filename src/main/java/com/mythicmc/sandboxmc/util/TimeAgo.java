package com.mythicmc.sandboxmc.util;

public final class TimeAgo {

    private static final long MINUTE = 60_000L;
    private static final long HOUR = 60 * MINUTE;
    private static final long DAY = 24 * HOUR;

    public static String format(long epochMillis) {
        long diff = System.currentTimeMillis() - epochMillis;
        if (diff < MINUTE) {
            return "just now";
        }
        long minutes = diff / MINUTE;
        if (minutes < 60) {
            return minutes + "m ago";
        }
        long hours = diff / HOUR;
        if (hours < 24) {
            return hours + "h ago";
        }
        long days = diff / DAY;
        if (days < 7) {
            return days + "d ago";
        }
        if (days < 30) {
            return (days / 7) + "w ago";
        }
        if (days < 365) {
            return (days / 30) + "mo ago";
        }
        return (days / 365) + "y ago";
    }

    public static String lastSeen(long epochMillis) {
        long diff = System.currentTimeMillis() - epochMillis;
        if (diff < MINUTE) {
            return "a moment ago";
        }
        long minutes = diff / MINUTE;
        if (minutes < 60) {
            return minutes + "m";
        }
        long hours = diff / HOUR;
        if (hours < 24) {
            return hours + "h";
        }
        long days = diff / DAY;
        if (days < 365) {
            return days + "d";
        }
        return (days / 365) + "y";
    }

    private TimeAgo() {
    }
}
