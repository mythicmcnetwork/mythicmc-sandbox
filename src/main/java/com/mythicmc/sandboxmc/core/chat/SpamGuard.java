package com.mythicmc.sandboxmc.core.chat;

import com.mythicmc.sandboxmc.core.config.Env;
import com.mythicmc.sandboxmc.core.input.Surface;
import com.mythicmc.sandboxmc.moderation.TextNormalizer;
import org.slf4j.Logger;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The chat spam gate: one decaying pressure per player, {@code cost = weight * (base + repeat + wall +
 * shouting + noise)} per message, halving every half-life; over the threshold the message is refused
 * and a cooldown starts that doubles per trip while heat is up. Pressure, not "N in T seconds": a
 * counter has a hard edge and no memory, so a macro pasting one advert every 2s sits under it forever.
 * Repeats are measured on the {@link TextNormalizer} compact form so leetspeak retypes are the same
 * line. Defaults (argued from typing speed): four pasted lines pass, the fifth is refused; the same
 * long advert is refused on its third send; a genuine double send is free. {@code SPAM_MODE=SHADOW}
 * runs the model without refusing; measure there before moving a threshold.
 */
public final class SpamGuard {

    public enum Mode { OFF, SHADOW, LIVE }

    /**
     * @param repeat   for an identical line, scaled by similarity squared, times {@code shortLineFactor}
     *                 under {@code shortLineChars} ("gg" twice is conversation)
     * @param wall     in full at {@code freeChars + wallScaleChars} characters
     * @param shouting in full for all caps; free under {@code shoutingAllowance} or {@code shoutingMinLetters}
     * @param noise    in full for no letters; free under {@code noiseAllowance} or {@code noiseMinChars}
     */
    public record Tuning(Mode mode, double halfLifeSeconds, double threshold,
                         double base, double repeat, double shortLineFactor, int shortLineChars,
                         double wall, int freeChars, int wallScaleChars,
                         double shouting, double shoutingAllowance, int shoutingMinLetters,
                         double noise, double noiseAllowance, int noiseMinChars,
                         double cooldownSeconds, double cooldownGrowth, double cooldownMaxSeconds,
                         double heatHalfLifeSeconds, double noticeSeconds,
                         double chatWeight, double commandWeight, double otherWeight,
                         int historySize, double forgetSeconds) {

        public Tuning {
            if (halfLifeSeconds <= 0 || threshold <= 0 || base < 0) {
                throw new IllegalArgumentException("half-life and threshold must be positive, base not negative");
            }
        }

        public static final Tuning DEFAULT = new Tuning(Mode.LIVE, 4.0, 4.5,
                1.0, 2.5, 0.5, 8, 1.0, 90, 120, 1.0, 0.6, 10, 1.0, 0.5, 6,
                4.0, 2.0, 60.0, 60.0, 3.0, 1.0, 1.0, 0.0, 5, 300.0);

        /** Every SPAM_* override; unset keeps the default. SPAM_WEIGHT_OTHER covers menu, sign and anvil fields. */
        public static Tuning fromEnv() {
            Tuning d = DEFAULT;
            Mode mode;
            try {
                mode = Mode.valueOf(Env.get("SPAM_MODE", d.mode.name()).trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                mode = d.mode;
            }
            return new Tuning(mode,
                    Env.getDouble("SPAM_HALF_LIFE", d.halfLifeSeconds), Env.getDouble("SPAM_THRESHOLD", d.threshold),
                    Env.getDouble("SPAM_COST_BASE", d.base), Env.getDouble("SPAM_COST_REPEAT", d.repeat),
                    d.shortLineFactor, d.shortLineChars,
                    Env.getDouble("SPAM_COST_WALL", d.wall), Env.getInt("SPAM_FREE_CHARS", d.freeChars),
                    d.wallScaleChars,
                    Env.getDouble("SPAM_COST_SHOUTING", d.shouting), d.shoutingAllowance, d.shoutingMinLetters,
                    Env.getDouble("SPAM_COST_NOISE", d.noise), d.noiseAllowance, d.noiseMinChars,
                    Env.getDouble("SPAM_COOLDOWN", d.cooldownSeconds),
                    Env.getDouble("SPAM_COOLDOWN_GROWTH", d.cooldownGrowth),
                    Env.getDouble("SPAM_COOLDOWN_MAX", d.cooldownMaxSeconds),
                    d.heatHalfLifeSeconds, d.noticeSeconds,
                    Env.getDouble("SPAM_WEIGHT_CHAT", d.chatWeight),
                    Env.getDouble("SPAM_WEIGHT_COMMAND", d.commandWeight),
                    Env.getDouble("SPAM_WEIGHT_OTHER", d.otherWeight),
                    d.historySize, d.forgetSeconds);
        }
    }

    /**
     * @param enforced          drop the message
     * @param notice            and tell the player (throttled, so the warning is not itself a flood)
     * @param retryAfterSeconds how long until they may speak again
     */
    public record Verdict(boolean enforced, boolean notice, double retryAfterSeconds) {
        static final Verdict PASS = new Verdict(false, false, 0);
    }

    private static final class Tracker {
        double pressure;
        double heat;
        long lastNanos;
        long heatNanos;
        long cooldownUntilNanos;
        long noticeNanos;
        final Deque<String> recent = new ArrayDeque<>();

        Tracker(long now) {
            lastNanos = now;
            heatNanos = now;
        }
    }

    private static final double NANOS_PER_SECOND = 1_000_000_000.0;
    private static final long SWEEP_INTERVAL_NANOS = 60L * 1_000_000_000L;
    private static final int SWEEP_MIN_TRACKED = 128;

    private final ConcurrentHashMap<UUID, Tracker> trackers = new ConcurrentHashMap<>();
    private final Tuning tuning;
    private volatile long lastSweepNanos = System.nanoTime();

    private SpamGuard(Tuning tuning) {
        this.tuning = tuning;
    }

    /** A bad SPAM_* value falls back to the defaults: a typo in a spam knob must not stop the boot. */
    public static SpamGuard fromEnv(Logger logger) {
        Tuning tuning;
        try {
            tuning = Tuning.fromEnv();
        } catch (IllegalArgumentException e) {
            tuning = Tuning.DEFAULT;
            logger.warn("SpamGuard: bad SPAM_* value ({}), falling back to the default tuning.", e.getMessage());
        }
        logger.info("SpamGuard {}: threshold {} pressure, half-life {}s, first cooldown {}s.",
                tuning.mode(), tuning.threshold(), tuning.halfLifeSeconds(), tuning.cooldownSeconds());
        return new SpamGuard(tuning);
    }

    /** Charges one message. A refused line is still remembered, so repeats are measured against it. */
    public Verdict check(UUID id, String text, Surface surface) {
        double weight = switch (surface) {
            case CHAT -> tuning.chatWeight();
            case COMMAND -> tuning.commandWeight();
            default -> tuning.otherWeight();
        };
        if (text.isBlank() || tuning.mode() == Mode.OFF || weight <= 0) {
            return Verdict.PASS;
        }
        long now = System.nanoTime();
        Tracker tracker = trackers.computeIfAbsent(id, key -> new Tracker(now));
        Verdict verdict;
        synchronized (tracker) {
            verdict = charge(tracker, text, weight, now);
        }
        sweep(now);
        return verdict;
    }

    public void forget(UUID id) {
        trackers.remove(id);
    }

    private Verdict charge(Tracker tracker, String text, double weight, long now) {
        String normalized = TextNormalizer.compact(text);
        double cost = weight * (tuning.base() + repeatCost(tracker, normalized) + wallCost(text)
                + shoutingCost(text) + noiseCost(text));
        tracker.pressure = tracker.pressure * decay(now - tracker.lastNanos, tuning.halfLifeSeconds()) + cost;
        tracker.lastNanos = now;
        if (!normalized.isEmpty()) {
            tracker.recent.addFirst(normalized);
            while (tracker.recent.size() > tuning.historySize()) {
                tracker.recent.removeLast();
            }
        }
        // Charged before the cooldown check, so hammering through a cooldown makes the next trip's growth bite.
        if (now < tracker.cooldownUntilNanos) {
            return refuse(tracker, seconds(tracker.cooldownUntilNanos - now), now);
        }
        if (tracker.pressure <= tuning.threshold()) {
            return Verdict.PASS;
        }
        tracker.heat = tracker.heat * decay(now - tracker.heatNanos, tuning.heatHalfLifeSeconds()) + 1;
        tracker.heatNanos = now;
        double wait = Math.min(tuning.cooldownMaxSeconds(),
                tuning.cooldownSeconds() * Math.pow(tuning.cooldownGrowth(), Math.max(0, tracker.heat - 1)));
        tracker.cooldownUntilNanos = now + (long) (wait * NANOS_PER_SECOND);
        return refuse(tracker, wait, now);
    }

    private Verdict refuse(Tracker tracker, double wait, long now) {
        boolean notice = seconds(now - tracker.noticeNanos) >= tuning.noticeSeconds();
        if (notice) {
            tracker.noticeNanos = now;
        }
        boolean enforced = tuning.mode() == Mode.LIVE;
        return new Verdict(enforced, notice && enforced, wait);
    }

    private double repeatCost(Tracker tracker, String normalized) {
        if (normalized.isEmpty()) {
            return 0;
        }
        double best = 0;
        for (String previous : tracker.recent) {
            best = Math.max(best, similarity(normalized, previous));
        }
        double factor = normalized.length() < tuning.shortLineChars() ? tuning.shortLineFactor() : 1.0;
        return tuning.repeat() * best * best * factor;
    }

    private double wallCost(String text) {
        int over = text.length() - tuning.freeChars();
        return over <= 0 ? 0 : tuning.wall() * Math.min(1.0, (double) over / tuning.wallScaleChars());
    }

    private double shoutingCost(String text) {
        long letters = text.chars().filter(Character::isLetter).count();
        long upper = text.chars().filter(c -> Character.isLetter(c) && Character.isUpperCase(c)).count();
        return letters < tuning.shoutingMinLetters() ? 0
                : tuning.shouting() * over((double) upper / letters, tuning.shoutingAllowance());
    }

    /**
     * Counted on the raw characters, not the normalized form: the normalizer reads {@code !} as an
     * {@code i}, so a row of exclamation marks would come out as a word. Any letter counts, so a line
     * of Chinese is as free as an English one.
     */
    private double noiseCost(String text) {
        long visible = text.chars().filter(c -> !Character.isWhitespace(c)).count();
        long letters = text.chars().filter(Character::isLetterOrDigit).count();
        return visible < tuning.noiseMinChars() ? 0
                : tuning.noise() * over(1.0 - (double) letters / visible, tuning.noiseAllowance());
    }

    /** How far {@code ratio} sits past {@code allowance}, as 0..1 of the room left above it. */
    private static double over(double ratio, double allowance) {
        return ratio <= allowance || allowance >= 1 ? 0 : Math.min(1.0, (ratio - allowance) / (1 - allowance));
    }

    /** Dice coefficient on character bigrams: unlike an edit distance it ignores where the change landed. */
    static double similarity(String a, String b) {
        if (a.equals(b)) {
            return 1;
        }
        if (a.length() < 2 || b.length() < 2) {
            return 0;
        }
        Map<String, Integer> bigrams = new HashMap<>();
        for (int i = 0; i < a.length() - 1; i++) {
            bigrams.merge(a.substring(i, i + 2), 1, Integer::sum);
        }
        int shared = 0;
        for (int i = 0; i < b.length() - 1; i++) {
            if (bigrams.merge(b.substring(i, i + 2), -1, Integer::sum) >= 0) {
                shared++;
            }
        }
        return 2.0 * shared / (a.length() - 1 + b.length() - 1);
    }

    private static double decay(long elapsedNanos, double halfLifeSeconds) {
        double dt = seconds(elapsedNanos);
        return dt <= 0 ? 1 : Math.pow(0.5, dt / halfLifeSeconds);
    }

    private static double seconds(long nanos) {
        return nanos / NANOS_PER_SECOND;
    }

    /** Catches trackers a caller never forgot; at most once a minute and only on a large map. */
    private void sweep(long now) {
        if (trackers.size() < SWEEP_MIN_TRACKED || now - lastSweepNanos < SWEEP_INTERVAL_NANOS) {
            return;
        }
        lastSweepNanos = now;
        long idle = (long) (tuning.forgetSeconds() * NANOS_PER_SECOND);
        trackers.values().removeIf(tracker -> {
            synchronized (tracker) {
                return now - tracker.lastNanos > idle && now > tracker.cooldownUntilNanos;
            }
        });
    }
}
