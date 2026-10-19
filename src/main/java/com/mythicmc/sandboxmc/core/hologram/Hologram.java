package com.mythicmc.sandboxmc.core.hologram;

import com.mythicmc.sandboxmc.core.placeholder.Placeholders;
import com.mythicmc.sandboxmc.core.text.RichText;
import com.mythicmc.sandboxmc.core.text.Text;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.EntityType;
import net.minestom.server.entity.Metadata;
import net.minestom.server.entity.MetadataDef;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.metadata.display.AbstractDisplayMeta;
import net.minestom.server.entity.metadata.display.TextDisplayMeta;
import net.minestom.server.instance.Instance;
import net.minestom.server.network.packet.server.play.EntityMetaDataPacket;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * A floating multi-line label, rendered as one {@code TEXT_DISPLAY} entity. Reusable and not tied to
 * NPCs: anything with a position can own one (an NPC's name, a warp marker, a leaderboard, a
 * hologram a player placed and edits).
 *
 * <p>There are two ways to use it, and they differ only in who writes the lines.</p>
 *
 * <p><b>Fixed</b>, through the {@code create} factories: the server's code writes the lines, they
 * are MiniMessage, and the label is spawned in one call. This is what an NPC label uses.</p>
 *
 * <pre>{@code
 * Hologram label = Hologram.create(instance, pos.add(0, 2.3, 0),
 *     "<brand>Spawn", "<gray>Right-click to warp");
 * label.setLines(List.of("<brand>Spawn", "<gray>12 online"));
 * label.remove();
 * }</pre>
 *
 * <p><b>Editable</b>, through the constructor: a player writes the lines through a menu, so they are
 * {@link RichText} - legacy {@code &} / {@code #RRGGBB} plus {@code {#RRGGBB:#RRGGBB}} gradients and
 * inline {@code {icon:diamond_sword}} item icons - and italics are kept exactly as typed. Construct
 * it empty, edit lines by index, and {@link #spawn} it when its owner is placed.</p>
 *
 * <pre>{@code
 * Hologram holo = new Hologram();
 * holo.addLine("&bWelcome, %player_name%");
 * holo.spawn(instance, pos);
 * }</pre>
 *
 * <p>A line holding a known {@code %token%} renders <b>per viewer</b>: the shared entity carries no
 * text and each viewer is sent their own resolved text packet, so {@code %player_ping%} is correct
 * for them and {@code %server_online%} stays live, all from plain Java and no NMS. Because the lines
 * are one entity, one token anywhere puts the whole label on the per-viewer path, which is still
 * a single packet per viewer rather than one per line. A label with no token keeps one shared text.
 * Time-varying tokens stay current through a shared timer, so call {@link #startRefreshLoop()} once
 * at startup on any server that registers placeholders.</p>
 */
public final class Hologram {

    /** The most lines a hologram will hold. Anything past this is dropped rather than truncated. */
    public static final int MAX_LINES = 20;

    /** No panel: fully transparent, so only the text shows. */
    public static final int NO_BACKGROUND = 0;

    /**
     * A translucent black panel behind the text (ARGB), close to what the client draws behind a
     * nametag. Subtle, so light and dark text both read.
     */
    private static final int BACKGROUND = 0x40000000;

    /**
     * The height of one rendered line, in blocks. Only {@link Anchor#BOTTOM} uses it, to work out
     * how far to lift a growing label so its bottom line stays put.
     */
    private static final double LINE_HEIGHT = 0.27;

    private static final Duration REFRESH_INTERVAL = Duration.ofSeconds(2);

    /** Every spawned hologram, so the shared refresh loop can keep placeholder lines live. */
    private static final Set<Hologram> ACTIVE = ConcurrentHashMap.newKeySet();

    /**
     * How a line's markup is read. The split is who wrote the line, not which looks better: the
     * server's own strings are MiniMessage so the custom tags resolve, and a line a player typed is
     * legacy with its italics left alone, because forcing them off would silently discard styling
     * they asked for.
     */
    public enum Markup {

        /** MiniMessage, non-italic by default. Strings the server's code writes. */
        NETWORK(Text::parse),

        /**
         * Legacy {@code &} / {@code #RRGGBB} plus the brace tokens on top of it - a
         * {@code {#RRGGBB:#RRGGBB}} gradient and an inline {@code {icon:diamond_sword}} - with
         * italics as written. Text a player typed. See {@link RichText}.
         */
        PLAYER(RichText::render);

        private final Function<String, Component> renderer;

        Markup(Function<String, Component> renderer) {
            this.renderer = renderer;
        }

        Component render(String line) {
            return line == null || line.isEmpty() ? Component.empty() : renderer.apply(line);
        }
    }

    /**
     * Which part of the label sits at the position it was given.
     *
     * <p>This exists because the two uses want opposite things when a line is added. A fixed label
     * is positioned once against something it belongs to, so it should stay put and grow evenly
     * about that spot. An editable label is anchored to the thing underneath it, an NPC's head or
     * the block an owner placed it on, so it has to grow upward or a second line sinks into the
     * head.</p>
     */
    public enum Anchor {

        /** The label straddles the position. What every {@code create} factory has always done. */
        CENTER,

        /** The bottom line sits at the position and further lines stack upward above it. */
        BOTTOM
    }

    /**
     * Everything about how a label looks, as one value, so a caller can read the whole style off a
     * hologram, store it and hand it back later without knowing which setters exist.
     *
     * <p>The enums are carried as names rather than as the Minestom types on purpose: this is what a
     * house sidecar and any other store writes, and a name survives a Minestom version that
     * reorders a constant where an ordinal would not.</p>
     *
     * @param background   packed ARGB. The alpha byte is the panel opacity, so
     *                     {@link #NO_BACKGROUND} (alpha 0) is no panel at all
     * @param billboard    a {@link AbstractDisplayMeta.BillboardConstraints} name
     * @param textOpacity  0 (invisible) to 255 (solid)
     * @param seeThrough   whether the text draws through blocks
     * @param textShadow   whether the text casts the vanilla drop shadow
     * @param alignment    a {@link TextDisplayMeta.Alignment} name, for multi-line labels
     */
    public record Style(int background, String billboard, int textOpacity, boolean seeThrough,
                        boolean textShadow, String alignment) {
    }

    /** Fully opaque text. The value the client uses when nothing sets it. */
    public static final int OPAQUE_TEXT = 255;

    private final List<String> lines = new ArrayList<>();
    /** Lines written for each viewer, in their own language. Null for a label everyone reads alike. */
    private Function<Player, List<String>> linesFor;
    private final Markup markup;
    private final Anchor anchorMode;

    private AbstractDisplayMeta.BillboardConstraints billboard;
    private int background;
    private int textOpacity = OPAQUE_TEXT;
    private boolean seeThrough = false;
    private boolean textShadow = false;

    /** A server-wide floor: when on, every hologram casts the shadow whatever its own style says. */
    private static volatile boolean alwaysShadow = false;
    private TextDisplayMeta.Alignment alignment = TextDisplayMeta.Alignment.CENTER;

    private Display display;
    private Instance instance;
    private Pos anchor;
    private Runnable onChange;

    /**
     * An editable hologram: lines a player typed, growing upward from its anchor, with the panel
     * behind them so it reads like the nametag stack it replaces. Empty until a line is added and
     * unplaced until {@link #spawn}.
     */
    public Hologram() {
        this(Markup.PLAYER, Anchor.BOTTOM, AbstractDisplayMeta.BillboardConstraints.VERTICAL, BACKGROUND);
    }

    /**
     * An editable hologram with an explicit look.
     *
     * <p>{@code billboard} {@code VERTICAL} keeps the board upright and turns it about the vertical
     * axis only, which is what a tall stack wants: {@code CENTER} tracks the viewer's head on both
     * axes, so standing close to or below a ten line board tips the whole thing over. {@code
     * background} is packed ARGB, and {@link #NO_BACKGROUND} is the right choice above an NPC, where
     * the figure already anchors the text and a dark slab reads as a box stuck to the wall.</p>
     */
    public Hologram(Markup markup, Anchor anchorMode,
                    AbstractDisplayMeta.BillboardConstraints billboard, int background) {
        this.markup = markup;
        this.anchorMode = anchorMode;
        this.billboard = billboard;
        this.background = background;
    }

    // --- fixed labels --------------------------------------------------------

    /** Spawn a hologram at {@code pos} with these lines (top to bottom), head-tracking. */
    public static Hologram create(Instance instance, Pos pos, List<String> lines) {
        return create(instance, pos, AbstractDisplayMeta.BillboardConstraints.CENTER, lines);
    }

    /**
     * Spawn a hologram with an explicit billboard constraint.
     *
     * <p>{@code CENTER} tracks the viewer's head on both axes, so the label tips toward whoever is
     * reading it. That is fine for a one or two line tag, but a tall board pivots noticeably when
     * you stand close or below it. {@code VERTICAL} keeps the board upright and only turns it about
     * the vertical axis, which suits tall boards.
     */
    public static Hologram create(Instance instance, Pos pos,
                                  AbstractDisplayMeta.BillboardConstraints billboard, List<String> lines) {
        return create(instance, pos, billboard, BACKGROUND, lines);
    }

    /**
     * Spawn a hologram with an explicit billboard and panel colour.
     *
     * <p>{@code background} is packed ARGB. Alpha 0 is no panel at all, just floating text, which is
     * what an NPC label wants: the figure underneath already anchors the label, and a dark slab
     * behind a ten line selector reads as a box stuck to the wall.</p>
     */
    public static Hologram create(Instance instance, Pos pos,
                                  AbstractDisplayMeta.BillboardConstraints billboard,
                                  int background, List<String> lines) {
        Hologram hologram = new Hologram(Markup.NETWORK, Anchor.CENTER, billboard, background);
        hologram.setLines(lines);
        hologram.spawn(instance, pos);
        return hologram;
    }

    /** Spawn a hologram with these lines. */
    public static Hologram create(Instance instance, Pos pos, String... lines) {
        return create(instance, pos, List.of(lines));
    }

    // --- the refresh loop ----------------------------------------------------

    /**
     * Start the one shared loop that re-pushes placeholder lines to their viewers on every spawned
     * hologram, so {@code %server_online%} and friends stay current without an edit. Idempotent in
     * effect but meant to be called exactly once at startup.
     */
    public static void startRefreshLoop() {
        MinecraftServer.getSchedulerManager().buildTask(() -> {
            for (Hologram hologram : ACTIVE) {
                hologram.refresh();
            }
        }).repeat(REFRESH_INTERVAL).schedule();
    }

    // --- line editing --------------------------------------------------------

    public List<String> lines() {
        return List.copyOf(lines);
    }

    public int size() {
        return lines.size();
    }

    public boolean isFull() {
        return lines.size() >= MAX_LINES;
    }

    /**
     * Draw the label per viewer: {@code linesFor} writes each reader's lines, so a player reads it in
     * their own language. Called again on the refresh loop, so a language switch shows within a few
     * seconds and a live value (a player count) can be read straight from the function. The plain
     * lines still size the label; keep them the same length as what the function returns.
     */
    public void localize(Function<Player, List<String>> linesFor) {
        this.linesFor = linesFor;
        render();
    }

    /** Run {@code hook} after every (re)render, used to keep a clickable hitbox in sync. */
    public void onChange(Runnable hook) {
        this.onChange = hook;
    }

    /** Append a line. Ignored when already at {@link #MAX_LINES}. */
    public void addLine(String text) {
        if (lines.size() >= MAX_LINES) {
            return;
        }
        lines.add(text == null ? "" : text);
        render();
    }

    public void setLine(int index, String text) {
        if (index < 0 || index >= lines.size()) {
            return;
        }
        lines.set(index, text == null ? "" : text);
        render();
    }

    public void removeLine(int index) {
        if (index < 0 || index >= lines.size()) {
            return;
        }
        lines.remove(index);
        render();
    }

    /** Replace the lines in place (a live count, a status). */
    public void setLines(List<String> newLines) {
        lines.clear();
        for (String line : newLines) {
            if (lines.size() >= MAX_LINES) {
                break;
            }
            lines.add(line == null ? "" : line);
        }
        render();
    }

    // --- placement -----------------------------------------------------------

    /**
     * Place (or re-place) the hologram. Where {@code anchor} sits on the label is
     * {@link Anchor}: the bottom line for an editable one, the middle for a fixed one.
     */
    public void spawn(Instance instance, Pos anchor) {
        this.instance = instance;
        this.anchor = anchor;
        ACTIVE.add(this); // join the placeholder refresh loop
        render();
    }

    /** Move the label to a new anchor. */
    public void teleport(Pos anchor) {
        this.anchor = anchor;
        render();
    }

    /** Despawn it. Call when the owner is removed. */
    public void remove() {
        ACTIVE.remove(this);
        if (display != null) {
            display.remove();
            display = null;
        }
    }

    /**
     * The vertical span of the visible label, in blocks. Zero when there are no lines. A caller
     * sizing a hitbox to cover the hologram uses this.
     */
    public double stackHeight() {
        int n = lines.size();
        return n <= 0 ? 0 : (n - 1) * LINE_HEIGHT + 0.3;
    }

    /** The underlying display entity, or null before it is spawned or while it has no lines. */
    public Entity entity() {
        return display;
    }

    // --- style ---------------------------------------------------------------

    /**
     * The whole look as one value, for a caller that stores it (a house sidecar) and hands it back
     * with {@link #style(Style)}.
     */
    public Style style() {
        return new Style(background, billboard.name(), textOpacity, seeThrough, textShadow,
                alignment.name());
    }

    /**
     * Restore a stored look. Unknown or missing enum names fall back to what the hologram already
     * has rather than throwing, so a sidecar written by a newer build, or by a Minestom that has
     * since renamed a constant, still loads the label instead of dropping it.
     */
    public void style(Style style) {
        if (style == null) {
            return;
        }
        this.background = style.background();
        this.billboard = enumOr(AbstractDisplayMeta.BillboardConstraints.class, style.billboard(), billboard);
        this.textOpacity = Math.max(0, Math.min(OPAQUE_TEXT, style.textOpacity()));
        this.seeThrough = style.seeThrough();
        this.textShadow = style.textShadow();
        this.alignment = enumOr(TextDisplayMeta.Alignment.class, style.alignment(), alignment);
        applyStyle();
    }

    /** The panel behind the text, packed ARGB. Alpha 0 is no panel. */
    public int background() {
        return background;
    }

    public void background(int argb) {
        this.background = argb;
        applyStyle();
    }

    /** The panel's opacity alone, 0 to 255, keeping whatever colour it already has. */
    public int backgroundOpacity() {
        return (background >>> 24) & 0xFF;
    }

    public void backgroundOpacity(int alpha) {
        int clamped = Math.max(0, Math.min(255, alpha));
        background((background & 0x00FFFFFF) | (clamped << 24));
    }

    /** The panel's colour alone, as RGB, keeping whatever opacity it already has. */
    public int backgroundColor() {
        return background & 0x00FFFFFF;
    }

    public void backgroundColor(int rgb) {
        background((background & 0xFF000000) | (rgb & 0x00FFFFFF));
    }

    public AbstractDisplayMeta.BillboardConstraints billboard() {
        return billboard;
    }

    public void billboard(AbstractDisplayMeta.BillboardConstraints constraints) {
        this.billboard = constraints;
        applyStyle();
    }

    /** How solid the text is, 0 to 255. */
    public int textOpacity() {
        return textOpacity;
    }

    public void textOpacity(int opacity) {
        this.textOpacity = Math.max(0, Math.min(OPAQUE_TEXT, opacity));
        applyStyle();
    }

    /** Whether the text draws through blocks. */
    public boolean seeThrough() {
        return seeThrough;
    }

    public void seeThrough(boolean value) {
        this.seeThrough = value;
        applyStyle();
    }

    /**
     * Make every hologram on this server cast the drop shadow, set once at boot before any spawns.
     * A server-wide rule rather than a per-label choice, so a saved style cannot turn it back off.
     */
    public static void alwaysShadow(boolean value) {
        alwaysShadow = value;
    }

    /** Whether the text casts the vanilla drop shadow. */
    public boolean textShadow() {
        return textShadow;
    }

    public void textShadow(boolean value) {
        this.textShadow = value;
        applyStyle();
    }

    /** How multiple lines line up against each other. */
    public TextDisplayMeta.Alignment alignment() {
        return alignment;
    }

    public void alignment(TextDisplayMeta.Alignment value) {
        this.alignment = value;
        applyStyle();
    }

    /**
     * Push the current look onto the entity. Safe before it is spawned: a hologram with no lines has
     * no display, and the style is applied when one is built.
     */
    private void applyStyle() {
        if (display == null) {
            return;
        }
        TextDisplayMeta meta = display.meta();
        meta.setBillboardRenderConstraints(billboard);
        meta.setBackgroundColor(background);
        meta.setTextOpacity((byte) textOpacity);
        meta.setSeeThrough(seeThrough);
        meta.setShadow(textShadow || alwaysShadow);
        meta.setAlignment(alignment);
    }

    private static <E extends Enum<E>> E enumOr(Class<E> type, String name, E fallback) {
        if (name == null) {
            return fallback;
        }
        try {
            return Enum.valueOf(type, name);
        } catch (IllegalArgumentException unknown) {
            return fallback;
        }
    }

    // --- rendering -----------------------------------------------------------

    /**
     * Re-push the resolved text to the current viewers, with no entity churn and no teleport. The
     * cheap path for the refresh loop; a label with no placeholder is a no-op.
     */
    private void refresh() {
        if (display != null) {
            display.pushViewerText();
        }
    }

    /** Reconcile the display entity with the current lines, reused in place so there is no flicker. */
    private void render() {
        if (instance == null || anchor == null) {
            return;
        }
        if (lines.isEmpty()) {
            if (display != null) {
                display.remove();
                display = null;
            }
            fireOnChange();
            return;
        }
        if (display == null) {
            display = new Display(this);
            // A display entity still falls without this: it would spawn at the offset and drop to
            // the ground, so the label ends up at the owner's feet instead of above its head.
            display.setNoGravity(true);
            applyStyle();
        }
        applyText();
        Pos pos = position();
        if (display.getInstance() == null) {
            display.setInstance(instance, pos);
        } else {
            display.teleport(pos);
        }
        fireOnChange();
    }

    /**
     * Where the entity itself goes. {@link Anchor#CENTER} is the anchor untouched, which is what the
     * factories have always done and is why a fixed label cannot shift under this change. {@link
     * Anchor#BOTTOM} lifts the entity by half the block's growth, since the client centres the lines
     * on the entity, so the bottom line stays where it was put and new lines appear above it.
     */
    private Pos position() {
        if (anchorMode == Anchor.CENTER) {
            return anchor;
        }
        return anchor.add(0, (lines.size() - 1) * LINE_HEIGHT / 2.0, 0);
    }

    /**
     * Push the current lines onto the entity, shared or per viewer as the lines dictate. A label
     * that holds a token carries no shared text at all, so a client never briefly shows a literal
     * {@code %token%} before its own packet lands.
     */
    private void applyText() {
        boolean perViewer = linesFor != null || lines.stream().anyMatch(Placeholders::containsPlaceholder);
        display.perViewer = perViewer;
        if (perViewer) {
            display.meta().setText(Component.empty());
            display.pushViewerText();
        } else {
            display.meta().setText(join(lines.stream().map(markup::render).toList()));
        }
    }

    /** The lines as this viewer sees them, every token resolved against them. */
    private Component renderFor(Player viewer) {
        List<String> source = linesFor != null ? linesFor.apply(viewer) : lines;
        return join(source.stream()
                .map(line -> markup.render(Placeholders.setPlaceholders(viewer, line)))
                .toList());
    }

    private void fireOnChange() {
        if (onChange != null) {
            onChange.run();
        }
    }

    private static Component join(List<Component> rendered) {
        return Component.join(JoinConfiguration.newlines(), rendered);
    }

    /**
     * The label's one entity. A subclass rather than a plain {@code Entity} so a viewer who has just
     * been sent the spawn packet can immediately be sent their own resolved text, which is the only
     * hook that makes per-viewer text work for someone walking into render distance.
     */
    private static final class Display extends Entity {

        private final Hologram hologram;
        private boolean perViewer;
        /** What each viewer was last sent, so the refresh loop only sends a line that changed. */
        private final Map<java.util.UUID, Component> sent = new java.util.concurrent.ConcurrentHashMap<>();

        Display(Hologram hologram) {
            super(EntityType.TEXT_DISPLAY);
            this.hologram = hologram;
        }

        TextDisplayMeta meta() {
            return (TextDisplayMeta) getEntityMeta();
        }

        /**
         * A VERTICAL label is tilted by its own pitch on the client, and a label riding a player is
         * handed the player's head pitch, so it tipped whenever the wearer looked up or down. Level.
         */
        @Override
        protected void setPositionInternal(Pos newPosition, float headRotation) {
            boolean vertical = hologram.billboard == AbstractDisplayMeta.BillboardConstraints.VERTICAL;
            super.setPositionInternal(vertical ? newPosition.withPitch(0) : newPosition, headRotation);
        }

        /** Re-send each viewer their freshly resolved text. No-op for a label with no token. */
        void pushViewerText() {
            if (!perViewer) {
                return;
            }
            for (Player viewer : getViewers()) {
                send(viewer, false);
            }
        }

        private void send(Player viewer, boolean always) {
            Component text = hologram.renderFor(viewer);
            Component before = sent.put(viewer.getUuid(), text);
            if (always || !text.equals(before)) {
                viewer.sendPacket(textPacket(text));
            }
        }

        @Override
        public void updateOldViewer(Player viewer) {
            super.updateOldViewer(viewer);
            sent.remove(viewer.getUuid());
        }

        @Override
        public void updateNewViewer(Player viewer) {
            super.updateNewViewer(viewer); // spawn + shared metadata first
            if (perViewer) {
                send(viewer, true);
            }
        }

        /** A metadata packet that sets only this entity's displayed text, for one viewer. */
        private EntityMetaDataPacket textPacket(Component text) {
            Map<Integer, Metadata.Entry<?>> entries = new HashMap<>();
            entries.put(MetadataDef.TextDisplay.TEXT.index(), Metadata.Component(text));
            return new EntityMetaDataPacket(getEntityId(), entries);
        }
    }
}
