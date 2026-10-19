package com.mythicmc.sandboxmc.build.support;

import java.time.Duration;
import java.util.concurrent.TimeUnit;
import com.mythicmc.sandboxmc.text.Strings;

public final class TimeFmt {
    private TimeFmt() {
    }

    public static String naturalTime(long timestamp) {
        long durationMs = Math.abs(System.currentTimeMillis() - timestamp);
        long days = TimeUnit.MILLISECONDS.toDays(durationMs);
        if (days >= 1) {
            return days == 1
                    ? Strings.text("build.support.time-fmt.natural.days.one", "n", days)
                    : Strings.text("build.support.time-fmt.natural.days.many", "n", days);
        }
        long hours = TimeUnit.MILLISECONDS.toHours(durationMs);
        if (hours >= 1) {
            return hours == 1
                    ? Strings.text("build.support.time-fmt.natural.hours.one", "n", hours)
                    : Strings.text("build.support.time-fmt.natural.hours.many", "n", hours);
        }
        long minutes = TimeUnit.MILLISECONDS.toMinutes(durationMs);
        if (minutes >= 1) {
            return minutes == 1
                    ? Strings.text("build.support.time-fmt.natural.minutes.one", "n", minutes)
                    : Strings.text("build.support.time-fmt.natural.minutes.many", "n", minutes);
        }
        return Strings.text("build.support.time-fmt.natural.moments-ago");
    }

    public static String singleLetterAgo(long timestamp) {
        long durationMs = Math.abs(System.currentTimeMillis() - timestamp);
        return singleLetterDuration(durationMs);
    }

    public static String singleLetterDuration(long durationMs) {
        long days = TimeUnit.MILLISECONDS.toDays(durationMs);
        if (days >= 1) {
            return days + Strings.text("build.support.time-fmt.unit.days");
        }
        long hours = TimeUnit.MILLISECONDS.toHours(durationMs);
        if (hours >= 1) {
            return hours + Strings.text("build.support.time-fmt.unit.hours");
        }
        long minutes = TimeUnit.MILLISECONDS.toMinutes(durationMs);
        if (minutes >= 1) {
            return minutes + Strings.text("build.support.time-fmt.unit.minutes");
        }
        long seconds = TimeUnit.MILLISECONDS.toSeconds(durationMs);
        if (seconds >= 1) {
            return seconds + Strings.text("build.support.time-fmt.unit.seconds");
        }
        return Strings.text("build.support.time-fmt.now");
    }

    public static String duration(Duration duration) {
        long seconds = duration.toSeconds();
        if (seconds < 60) {
            return seconds + Strings.text("build.support.time-fmt.unit.seconds");
        }
        long minutes = seconds / 60;
        if (minutes < 60) {
            return minutes + Strings.text("build.support.time-fmt.unit.minutes");
        }
        long hours = minutes / 60;
        if (hours < 24) {
            return hours + Strings.text("build.support.time-fmt.unit.hours");
        }
        return (hours / 24) + Strings.text("build.support.time-fmt.unit.days");
    }
}
