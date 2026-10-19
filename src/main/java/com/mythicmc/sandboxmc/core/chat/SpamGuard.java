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
import java.util.function.LongSupplier;
import java.util.function.Predicate;

/**
 * The chat spam gate: one decaying pressure value per player, charged per submission and refusing
 * the message once it goes over. Chat runs it after the word filter ({@code ChatFormatter}), and
 * like the filter it refuses a message and nothing else. It never mutes, kicks or bans.
 *
 * <p><b>Why pressure rather than a counter.</b> The obvious antispam is "N messages in T seconds",
 * and it is wrong in both directions at once. It has a hard edge, so four messages in a window pass
 * and the fifth is refused no matter how far apart they were, and it has no memory of what was
 * said, so a macro pasting the same advert every two seconds sits under every counter forever while
 * a player answering three questions quickly is cut off. This charges a cost per message into a
 * value that decays continuously, so the two things that actually make chat unreadable, RATE and
 * SAMENESS, both push on the same number, and everything else a spammer does (a wall of text,
 * shouting, a line of pure symbols) adds to the same total instead of needing its own rule and its
 * own threshold.</p>
 *
 * <p>The cost of one message is</p>
 *
 * <pre>
 * cost = weight * (base + repeat + wall + shouting + noise)
 * </pre>
 *
 * <p>where {@code repeat} is driven by the similarity of this line to the last few, measured on the
 * {@link TextNormalizer} compact form so retyping it as {@code fr33 r4nks!!} is the same line to
 * this gate; {@code wall} charges for length past a free allowance; {@code shouting} charges for
 * the caps ratio past an allowance; and {@code noise} charges a line that is mostly not letters.
 * Pressure decays by half every {@link Decay#halfLifeSeconds}, so between two messages
 * {@code p *= 0.5 ^ (dt / halfLife)}. Over {@link Decay#threshold} the message is refused, the
 * player is put on a cooldown, and the cooldown doubles for each further trip while their heat is
 * up, so an accidental double send costs a few seconds and a determined flooder walks itself up to
 * the cap.</p>
 *
 * <p><b>Tuning is the point, so tuning does not need a rebuild.</b> Every number lives in
 * {@link Tuning}, and {@link Tuning#fromEnv} reads all of them from the environment, so a server can
 * be retuned by restarting with a different value instead of by rebuilding. {@code SPAM_MODE} has
 * three states: {@code LIVE} refuses, {@code SHADOW}
 * runs the whole model and logs what it WOULD have refused while letting every message through, and
 * {@code OFF} is out of the path entirely. Measure in shadow on real traffic before moving a
 * threshold on a hunch: the defaults below are argued from what a human can physically type, not
 * from a measurement, and the day there is a measurement it beats the argument.</p>
 *
 * <p><b>Deliberately platform-free.</b> No Minestom, no Adventure, no database: a {@link UUID}, the
 * text, and a {@link Surface} in, a {@link Verdict} out. The caller owns telling the player.</p>
 *
 * <p>Thread-safe and lock-free between players (one lock per tracked player, held for the length of
 * one arithmetic pass), so it is safe to call straight off a tick.</p>
 */
public final class SpamGuard {

    /** How this guard behaves ({@code SPAM_MODE}). */
    public enum Mode {
        /** Not in the path: no state kept, every message passes. */
        OFF,
        /** The full model runs and trips are reported, but nothing is ever refused. */
        SHADOW,
        /** Trips refuse the message. */
        LIVE
    }

    /** What pushed a submission over, so the line the player reads names the actual cause. */
    public enum Reason {
        /** Nothing: the submission is under the threshold. */
        NONE,
        /** Too many messages too close together, none of them individually expensive. */
        RATE,
        /** This line is the same as one they just sent (after normalization). */
        REPEAT,
        /** A wall of text. */
        WALL,
        /** Mostly capitals. */
        SHOUTING,
        /** Mostly not letters: a line of symbols. */
        NOISE,
        /** Already on a cooldown from an earlier trip. */
        COOLDOWN
    }

    /** How fast pressure drains, and how much of it is allowed. */
    public record Decay(double halfLifeSeconds, double threshold) {
        public Decay {
            if (halfLifeSeconds <= 0 || threshold <= 0) {
                throw new IllegalArgumentException("halfLifeSeconds and threshold must be positive");
            }
        }
    }

    /**
     * What one message costs. {@link #base} is the price of speaking at all, so it alone decides the
     * pure-rate limit; the rest are surcharges for the shapes that make a line spam rather than
     * chat.
     *
     * @param base             charged for every message, so rate alone can trip the gate
     * @param repeat           charged at full weight for an identical line, scaled by similarity squared
     * @param shortLineFactor  what the repeat charge is multiplied by for a line under
     *                         {@link #shortLineChars}, because "gg" twice is conversation and a
     *                         repeated sentence is not
     * @param shortLineChars   the normalized length under which a line counts as short
     * @param wall             charged in full for a message at or past {@code freeChars + wallScaleChars}
     * @param freeChars        message length that costs nothing
     * @param wallScaleChars   how many chars past the free allowance reach the full wall charge
     * @param shouting         charged in full for an all-caps line
     * @param shoutingAllowance caps ratio that costs nothing (0.6 = more than half in caps is fine)
     * @param shoutingMinLetters lines shorter than this are never charged for caps, so "OK" and an
     *                         acronym are free
     * @param noise            charged in full for a line with no letters at all
     * @param noiseAllowance   the non-letter ratio that costs nothing
     * @param noiseMinChars    lines shorter than this are never charged for noise, so "!!!" is free
     */
    public record Costs(double base, double repeat, double shortLineFactor, int shortLineChars,
                        double wall, int freeChars, int wallScaleChars,
                        double shouting, double shoutingAllowance, int shoutingMinLetters,
                        double noise, double noiseAllowance, int noiseMinChars) {
        public Costs {
            // Zero is allowed and means something: a base of 0 charges nothing for speaking, so only
            // the shapes (repeat, wall, shouting, noise) can trip the gate and pure rate never does.
            if (base < 0) {
                throw new IllegalArgumentException("base cost cannot be negative");
            }
        }
    }

    /**
     * What a trip costs the player. The first is short on purpose: the common trip is a double send
     * or an excited burst, and the point is to slow the line down, not to punish. Growth is what
     * separates that from a macro, which keeps going and walks itself to {@link #maxSeconds}.
     *
     * @param baseSeconds       the first cooldown
     * @param growth            multiplier per further trip while heat is up
     * @param maxSeconds        the ceiling, so nothing here can silence someone for long
     * @param heatHalfLifeSeconds how fast trips are forgotten, which is what makes growth reset
     * @param noticeSeconds     minimum gap between two refusal lines, so the warning cannot itself
     *                          become the flood a flooder sees
     */
    public record Cooldown(double baseSeconds, double growth, double maxSeconds,
                           double heatHalfLifeSeconds, double noticeSeconds) {
    }

    /**
     * Per surface multiplier on the whole cost. Zero takes a surface out of the gate.
     *
     * <p>Only what other players read is limited. Chat and commands are broadcast or act on the
     * server, so they carry the full charge; a search box, a sign or an anvil rename is one player
     * typing at themselves, and rate-limiting that would refuse a legitimate retype to prevent
     * nothing. The knob stays for a caller that puts a broadcast behind a menu field.</p>
     */
    public record Weights(double chat, double command, double other) {
    }

    /** Every number this gate has, in one place, so tuning is one object and one set of env vars. */
    public record Tuning(Mode mode, Decay decay, Costs costs, Cooldown cooldown, Weights weights,
                         int historySize, double forgetSeconds) {

        /**
         * The shipped tuning. The numbers were argued from what a person can physically type and
         * then replayed as scenarios against this exact class on a fake clock. When moving one of
         * these, check what it does to ordinary conversation before what it does to spam:
         *
         * <ul>
         *   <li>Half-life 4s with a threshold of 4.5 lets four messages be pasted back to back and
         *       refuses the fifth. Six sentences of real conversation reach 3.5 pressure at one every
         *       1.5 seconds and 4.4 at one every 0.8 seconds, so a fast typist and a burst of short
         *       answers both stay clean, while one message a second sustained trips on the seventh.</li>
         *   <li>Repeat 2.5 on top of base 1.0 means an identical long line costs 3.5. The measured
         *       effect: the same advert is refused on its third send even at five seconds apart, and
         *       stays refused when it is retyped in leetspeak, in capitals, spaced out, or with one
         *       number changed, because similarity is measured on the normalized form. The genuine
         *       double send is still free, reaching 4.34 of the 4.5 it would need.</li>
         *   <li>The wall allowance is 90 chars, longer than nearly every real chat line and well
         *       under Minecraft's 256 limit, so only a pasted block pays it.</li>
         * </ul>
         *
         * <p>Scenarios are a sanity check, not a measurement of real chat. The measurement is
         * {@link Mode#SHADOW} on a live box.</p>
         */
        public static final Tuning DEFAULT = new Tuning(
                Mode.LIVE,
                new Decay(4.0, 4.5),
                new Costs(1.0, 2.5, 0.5, 8,
                        1.0, 90, 120,
                        1.0, 0.6, 10,
                        1.0, 0.5, 6),
                new Cooldown(4.0, 2.0, 60.0, 60.0, 3.0),
                new Weights(1.0, 1.0, 0.0),
                5, 300.0);

        /**
         * The default tuning with every number overridable from the environment, so a box is retuned
         * by a restart rather than by a jar. Anything unset or unparseable keeps the default.
         *
         * <pre>
         * SPAM_MODE                 LIVE | SHADOW | OFF
         * SPAM_HALF_LIFE            seconds for pressure to halve
         * SPAM_THRESHOLD            pressure that refuses a message
         * SPAM_COST_BASE            per message
         * SPAM_COST_REPEAT          for an identical line
         * SPAM_COST_WALL            for a full wall of text
         * SPAM_FREE_CHARS           length that costs nothing
         * SPAM_COST_SHOUTING        for an all-caps line
         * SPAM_COST_NOISE           for a line with no letters
         * SPAM_COOLDOWN             first cooldown, seconds
         * SPAM_COOLDOWN_GROWTH      multiplier per further trip
         * SPAM_COOLDOWN_MAX         cooldown ceiling, seconds
         * SPAM_WEIGHT_CHAT          cost multiplier for chat (0 exempts it)
         * SPAM_WEIGHT_COMMAND       cost multiplier for commands
         * SPAM_WEIGHT_OTHER         cost multiplier for menu, sign and anvil fields
         * </pre>
         */
        public static Tuning fromEnv() {
            Tuning d = DEFAULT;
            return new Tuning(
                    mode(Env.get("SPAM_MODE", d.mode().name())),
                    new Decay(Env.getDouble("SPAM_HALF_LIFE", d.decay().halfLifeSeconds()),
                            Env.getDouble("SPAM_THRESHOLD", d.decay().threshold())),
                    new Costs(Env.getDouble("SPAM_COST_BASE", d.costs().base()),
                            Env.getDouble("SPAM_COST_REPEAT", d.costs().repeat()),
                            d.costs().shortLineFactor(), d.costs().shortLineChars(),
                            Env.getDouble("SPAM_COST_WALL", d.costs().wall()),
                            Env.getInt("SPAM_FREE_CHARS", d.costs().freeChars()),
                            d.costs().wallScaleChars(),
                            Env.getDouble("SPAM_COST_SHOUTING", d.costs().shouting()),
                            d.costs().shoutingAllowance(), d.costs().shoutingMinLetters(),
                            Env.getDouble("SPAM_COST_NOISE", d.costs().noise()),
                            d.costs().noiseAllowance(), d.costs().noiseMinChars()),
                    new Cooldown(Env.getDouble("SPAM_COOLDOWN", d.cooldown().baseSeconds()),
                            Env.getDouble("SPAM_COOLDOWN_GROWTH", d.cooldown().growth()),
                            Env.getDouble("SPAM_COOLDOWN_MAX", d.cooldown().maxSeconds()),
                            d.cooldown().heatHalfLifeSeconds(), d.cooldown().noticeSeconds()),
                    new Weights(Env.getDouble("SPAM_WEIGHT_CHAT", d.weights().chat()),
                            Env.getDouble("SPAM_WEIGHT_COMMAND", d.weights().command()),
                            Env.getDouble("SPAM_WEIGHT_OTHER", d.weights().other())),
                    d.historySize(), d.forgetSeconds());
        }

        private static Mode mode(String raw) {
            try {
                return Mode.valueOf(raw.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                return DEFAULT.mode();
            }
        }
    }

    /**
     * What the gate decided about one submission, with the numbers behind it so a tuning run can
     * read them instead of guessing.
     *
     * @param reason         what dominated the cost, {@link Reason#NONE} when nothing did
     * @param tripped        the model says this is spam
     * @param enforced       and the mode says to act on it, which is the only field a caller has to
     *                       check to know whether to drop the message
     * @param notice         a refusal line is due (throttled, so a flood does not answer itself)
     * @param pressure       pressure after charging this message
     * @param cost           what this message cost
     * @param retryAfterSeconds how long until they may speak again, 0 when nothing tripped
     */
    public record Verdict(Reason reason, boolean tripped, boolean enforced, boolean notice,
                          double pressure, double cost, double retryAfterSeconds) {

        static final Verdict PASS = new Verdict(Reason.NONE, false, false, false, 0, 0, 0);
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
            this.lastNanos = now;
            this.heatNanos = now;
        }
    }

    private static final double NANOS_PER_SECOND = 1_000_000_000.0;

    /** Sweep idle trackers no more often than this, and only when the map is worth sweeping. */
    private static final long SWEEP_INTERVAL_NANOS = 60L * 1_000_000_000L;
    private static final int SWEEP_MIN_TRACKED = 128;

    private final ConcurrentHashMap<UUID, Tracker> trackers = new ConcurrentHashMap<>();
    private final Tuning tuning;
    private final LongSupplier clock;
    private volatile Predicate<UUID> bypass = id -> false;
    private volatile long lastSweepNanos;

    private SpamGuard(Tuning tuning, LongSupplier clock) {
        this.tuning = tuning;
        this.clock = clock;
        this.lastSweepNanos = clock.getAsLong();
    }

    /** A guard on the given tuning, reading the wall clock. */
    public static SpamGuard of(Tuning tuning) {
        return new SpamGuard(tuning, System::nanoTime);
    }

    /**
     * A guard tuned from the environment, which is how the server builds one. A value that
     * cannot make a valid tuning (a half-life of zero, a negative cost) falls back to the shipped
     * defaults with a warning rather than throwing, because a typo in a spam knob must not be a
     * server that will not boot.
     */
    public static SpamGuard fromEnv(Logger logger) {
        Tuning tuning;
        try {
            tuning = Tuning.fromEnv();
        } catch (RuntimeException e) {
            tuning = Tuning.DEFAULT;
            if (logger != null) {
                logger.warn("SpamGuard: bad SPAM_* value ({}), falling back to the default tuning.",
                        e.getMessage());
            }
        }
        if (logger != null) {
            logger.info("SpamGuard {}: threshold {} pressure, half-life {}s, first cooldown {}s.",
                    tuning.mode(), tuning.decay().threshold(), tuning.decay().halfLifeSeconds(),
                    tuning.cooldown().baseSeconds());
        }
        return of(tuning);
    }

    /**
     * A guard on an injected nanosecond clock, so a tuning harness can replay a transcript of real
     * chat at its real timings in an instant instead of waiting out the half-life.
     */
    public static SpamGuard forReplay(Tuning tuning, LongSupplier nanoClock) {
        return new SpamGuard(tuning, nanoClock);
    }

    /** Who is never charged, typically staff. Replaces any previous predicate. */
    public SpamGuard bypass(Predicate<UUID> exempt) {
        this.bypass = exempt == null ? id -> false : exempt;
        return this;
    }

    public Tuning tuning() {
        return tuning;
    }

    /**
     * Charge one submission and say what to do with it. Never throws, never blocks, and records the
     * message either way, so a refused line still counts as the thing a repeat is measured against.
     */
    public Verdict check(UUID id, String text, Surface surface) {
        if (id == null || text == null || text.isBlank() || tuning.mode() == Mode.OFF) {
            return Verdict.PASS;
        }
        double weight = weightFor(surface);
        if (weight <= 0 || bypass.test(id)) {
            return Verdict.PASS;
        }
        long now = clock.getAsLong();
        Tracker tracker = trackers.computeIfAbsent(id, key -> new Tracker(now));
        Verdict verdict;
        synchronized (tracker) {
            verdict = charge(tracker, text, weight, now);
        }
        sweep(now);
        return verdict;
    }

    /** Drop a player's state, on disconnect. Their pressure would decay anyway; this is the tidy path. */
    public void forget(UUID id) {
        if (id != null) {
            trackers.remove(id);
        }
    }

    /** This player's current pressure, decayed to now. For a debug read-out, never for a decision. */
    public double pressure(UUID id) {
        Tracker tracker = id == null ? null : trackers.get(id);
        if (tracker == null) {
            return 0;
        }
        long now = clock.getAsLong();
        synchronized (tracker) {
            return tracker.pressure * decayFactor(now - tracker.lastNanos, tuning.decay().halfLifeSeconds());
        }
    }

    /** Seconds this player must wait before speaking, 0 when they are clear. */
    public double cooldownRemaining(UUID id) {
        Tracker tracker = id == null ? null : trackers.get(id);
        if (tracker == null) {
            return 0;
        }
        long now = clock.getAsLong();
        synchronized (tracker) {
            return Math.max(0, seconds(tracker.cooldownUntilNanos - now));
        }
    }

    /** The whole decision, on one player's tracker, under that tracker's lock. */
    private Verdict charge(Tracker tracker, String text, double weight, long now) {
        Costs costs = tuning.costs();
        String normalized = TextNormalizer.compact(text);

        double repeat = repeatCost(tracker, normalized, costs);
        double wall = wallCost(text, costs);
        double shouting = shoutingCost(text, costs);
        double noise = noiseCost(text, costs);
        double cost = weight * (costs.base() + repeat + wall + shouting + noise);

        tracker.pressure = tracker.pressure * decayFactor(now - tracker.lastNanos, tuning.decay().halfLifeSeconds())
                + cost;
        tracker.lastNanos = now;
        remember(tracker, normalized);

        // Still cooling from an earlier trip. The message is charged first, so hammering through a
        // cooldown keeps the pressure up and makes the next trip's growth bite.
        if (now < tracker.cooldownUntilNanos) {
            return refuse(tracker, Reason.COOLDOWN, cost, seconds(tracker.cooldownUntilNanos - now), now);
        }
        if (tracker.pressure <= tuning.decay().threshold()) {
            return new Verdict(Reason.NONE, false, false, false, tracker.pressure, cost, 0);
        }

        Cooldown cd = tuning.cooldown();
        tracker.heat = tracker.heat * decayFactor(now - tracker.heatNanos, cd.heatHalfLifeSeconds()) + 1;
        tracker.heatNanos = now;
        double wait = Math.min(cd.maxSeconds(),
                cd.baseSeconds() * Math.pow(cd.growth(), Math.max(0, tracker.heat - 1)));
        tracker.cooldownUntilNanos = now + (long) (wait * NANOS_PER_SECOND);
        return refuse(tracker, dominant(normalized, repeat, wall, shouting, noise), cost, wait, now);
    }

    /** A refusal, with the notice throttled so the warning cannot become the flood. */
    private Verdict refuse(Tracker tracker, Reason reason, double cost, double wait, long now) {
        boolean notice = seconds(now - tracker.noticeNanos) >= tuning.cooldown().noticeSeconds();
        if (notice) {
            tracker.noticeNanos = now;
        }
        boolean enforced = tuning.mode() == Mode.LIVE;
        return new Verdict(reason, true, enforced, notice && enforced, tracker.pressure, cost, wait);
    }

    /**
     * Which surcharge carried the message over, or plain rate when none of them stands out. This
     * only picks the wording the player reads, never whether they are refused.
     *
     * <p>A line with no word in it is called noise whatever else it charges. A row of exclamation
     * marks normalizes to a single letter, so the second one scores as a repeat and would otherwise
     * be answered with "you just sent that", which is true and is not what is wrong with it.</p>
     */
    private Reason dominant(String normalized, double repeat, double wall, double shouting, double noise) {
        if (noise > 0 && normalized.length() < 3) {
            return Reason.NOISE;
        }
        double top = Math.max(Math.max(repeat, wall), Math.max(shouting, noise));
        if (top < tuning.costs().base()) {
            return Reason.RATE;
        }
        if (top == repeat) {
            return Reason.REPEAT;
        }
        if (top == wall) {
            return Reason.WALL;
        }
        return top == shouting ? Reason.SHOUTING : Reason.NOISE;
    }

    /**
     * Sameness, charged on similarity squared so a paraphrase is nearly free and a copy is not.
     * Similarity is measured on the normalized form against the last few lines, which is what makes
     * this survive the evasion a plain equals check does not: retyping the advert with a different
     * number, in leetspeak, or in Cyrillic lookalikes lands on the same compact string.
     */
    private double repeatCost(Tracker tracker, String normalized, Costs costs) {
        if (normalized.isEmpty()) {
            return 0;
        }
        double best = 0;
        for (String previous : tracker.recent) {
            best = Math.max(best, similarity(normalized, previous));
        }
        double factor = normalized.length() < costs.shortLineChars() ? costs.shortLineFactor() : 1.0;
        return costs.repeat() * best * best * factor;
    }

    private double wallCost(String text, Costs costs) {
        int over = text.length() - costs.freeChars();
        return over <= 0 ? 0 : costs.wall() * Math.min(1.0, (double) over / costs.wallScaleChars());
    }

    private double shoutingCost(String text, Costs costs) {
        int letters = 0;
        int upper = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (Character.isLetter(c)) {
                letters++;
                if (Character.isUpperCase(c)) {
                    upper++;
                }
            }
        }
        if (letters < costs.shoutingMinLetters()) {
            return 0;
        }
        double ratio = (double) upper / letters;
        return costs.shouting() * over(ratio, costs.shoutingAllowance());
    }

    /**
     * A line that is mostly not letters: symbol art, a row of exclamation marks, a keysmash of
     * punctuation. Counted on the raw characters rather than on what the normalizer kept, because
     * the normalizer folds leetspeak and reads {@code !} as an {@code i}, so a row of exclamation
     * marks comes out of it as a word. Spaces are not counted either way, and any letter counts, so
     * a line of Chinese or an accented Spanish sentence is as free as an English one.
     */
    private double noiseCost(String text, Costs costs) {
        int visible = 0;
        int letters = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (Character.isWhitespace(c)) {
                continue;
            }
            visible++;
            if (Character.isLetterOrDigit(c)) {
                letters++;
            }
        }
        if (visible < costs.noiseMinChars()) {
            return 0;
        }
        return costs.noise() * over(1.0 - (double) letters / visible, costs.noiseAllowance());
    }

    /** How far {@code ratio} sits past {@code allowance}, as 0..1 of the room left above it. */
    private static double over(double ratio, double allowance) {
        if (ratio <= allowance || allowance >= 1) {
            return 0;
        }
        return Math.min(1.0, (ratio - allowance) / (1 - allowance));
    }

    /**
     * Dice coefficient on character bigrams: 1 for an identical string, near 1 for a line with a
     * word swapped or a number changed, near 0 for a different sentence. Cheap enough to run against
     * five history entries on the tick, and unlike an edit distance it does not care where the change
     * landed, which is what a spammer varies.
     */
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
            String gram = b.substring(i, i + 2);
            Integer left = bigrams.get(gram);
            if (left != null && left > 0) {
                bigrams.put(gram, left - 1);
                shared++;
            }
        }
        return 2.0 * shared / (a.length() - 1 + b.length() - 1);
    }

    private void remember(Tracker tracker, String normalized) {
        if (normalized.isEmpty()) {
            return;
        }
        tracker.recent.addFirst(normalized);
        while (tracker.recent.size() > tuning.historySize()) {
            tracker.recent.removeLast();
        }
    }

    private double weightFor(Surface surface) {
        Weights weights = tuning.weights();
        return switch (surface == null ? Surface.OTHER : surface) {
            case CHAT -> weights.chat();
            case COMMAND -> weights.command();
            default -> weights.other();
        };
    }

    private static double decayFactor(long elapsedNanos, double halfLifeSeconds) {
        double dt = seconds(elapsedNanos);
        return dt <= 0 ? 1 : Math.pow(0.5, dt / halfLifeSeconds);
    }

    private static double seconds(long nanos) {
        return nanos / NANOS_PER_SECOND;
    }

    /**
     * Drop trackers nobody has touched in a while. {@link #forget} on disconnect is the real path;
     * this only catches the player a caller forgot to report, so it runs at most once a minute and
     * only once the map is big enough to be worth walking.
     */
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
