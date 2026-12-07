package com.mythicmc.sandboxmc.core.hologram;

import com.mythicmc.sandboxmc.core.placeholder.Placeholders;
import com.mythicmc.sandboxmc.core.text.RichText;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.EntityType;
import net.minestom.server.entity.Metadata;
import net.minestom.server.entity.MetadataDef;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.metadata.display.AbstractDisplayMeta.BillboardConstraints;
import net.minestom.server.entity.metadata.display.TextDisplayMeta;
import net.minestom.server.instance.Instance;
import net.minestom.server.network.packet.server.play.EntityMetaDataPacket;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A player-written floating label, one {@code TEXT_DISPLAY} entity. Lines are {@link RichText} with
 * italics as typed; the bottom line sits at the anchor and further lines stack upward. A line holding
 * a {@code %token%} puts the whole label on the per-viewer path: the shared entity carries no text and
 * each viewer is sent their own resolved packet, kept live by {@link #startRefreshLoop()}.
 */
public final class Hologram {

    public static final int MAX_LINES = 20;
    /** A translucent black panel (ARGB), close to what the client draws behind a nametag. */
    private static final int BACKGROUND = 0x40000000;
    private static final int OPAQUE_TEXT = 255;
    private static final double LINE_HEIGHT = 0.27;
    private static final Set<Hologram> ACTIVE = ConcurrentHashMap.newKeySet();

    /**
     * The whole look as one value, as a house sidecar stores it. Enums are carried as names so a
     * Minestom version that reorders a constant still loads.
     *
     * @param background packed ARGB; alpha is the panel opacity
     */
    public record Style(int background, String billboard, int textOpacity, boolean seeThrough,
                        boolean textShadow, String alignment) {
    }

    private final List<String> lines = new ArrayList<>();
    /** VERTICAL keeps a tall board upright; CENTER tips it over when the viewer stands close or below. */
    private BillboardConstraints billboard = BillboardConstraints.VERTICAL;
    private int background = BACKGROUND;
    private int textOpacity = OPAQUE_TEXT;
    private boolean seeThrough;
    private boolean textShadow;
    private TextDisplayMeta.Alignment alignment = TextDisplayMeta.Alignment.CENTER;

    private Display display;
    private Instance instance;
    private Pos anchor;
    private Runnable onChange = () -> { };

    public static void startRefreshLoop() {
        MinecraftServer.getSchedulerManager().buildTask(() -> ACTIVE.forEach(Hologram::refresh))
                .repeat(Duration.ofSeconds(2)).schedule();
    }

    public List<String> lines() {
        return List.copyOf(lines);
    }

    public int size() {
        return lines.size();
    }

    public boolean isFull() {
        return lines.size() >= MAX_LINES;
    }

    /** Runs after every (re)render, to keep a clickable hitbox in sync. */
    public void onChange(Runnable hook) {
        this.onChange = hook;
    }

    public void addLine(String text) {
        if (!isFull()) {
            lines.add(text);
            render();
        }
    }

    public void setLine(int index, String text) {
        if (index >= 0 && index < lines.size()) {
            lines.set(index, text);
            render();
        }
    }

    public void removeLine(int index) {
        if (index >= 0 && index < lines.size()) {
            lines.remove(index);
            render();
        }
    }

    public void setLines(List<String> newLines) {
        lines.clear();
        newLines.stream().limit(MAX_LINES).map(line -> line == null ? "" : line).forEach(lines::add);
        render();
    }

    public void spawn(Instance instance, Pos anchor) {
        this.instance = instance;
        this.anchor = anchor;
        ACTIVE.add(this);
        render();
    }

    public void teleport(Pos anchor) {
        this.anchor = anchor;
        render();
    }

    public void remove() {
        ACTIVE.remove(this);
        if (display != null) {
            display.remove();
            display = null;
        }
    }

    /** The vertical span of the visible label in blocks, for sizing a hitbox. */
    public double stackHeight() {
        return lines.isEmpty() ? 0 : (lines.size() - 1) * LINE_HEIGHT + 0.3;
    }

    public Style style() {
        return new Style(background, billboard.name(), textOpacity, seeThrough, textShadow, alignment.name());
    }

    /** Unknown enum names keep the current value, so a sidecar from a newer build still loads the label. */
    public void style(Style style) {
        if (style == null) {
            return;
        }
        background = style.background();
        billboard = enumOr(BillboardConstraints.class, style.billboard(), billboard);
        textOpacity = Math.clamp(style.textOpacity(), 0, OPAQUE_TEXT);
        seeThrough = style.seeThrough();
        textShadow = style.textShadow();
        alignment = enumOr(TextDisplayMeta.Alignment.class, style.alignment(), alignment);
        applyStyle();
    }

    public int backgroundOpacity() {
        return (background >>> 24) & 0xFF;
    }

    public void backgroundOpacity(int alpha) {
        background = (background & 0x00FFFFFF) | (Math.clamp(alpha, 0, 255) << 24);
        applyStyle();
    }

    public int backgroundColor() {
        return background & 0x00FFFFFF;
    }

    public void backgroundColor(int rgb) {
        background = (background & 0xFF000000) | (rgb & 0x00FFFFFF);
        applyStyle();
    }

    public BillboardConstraints billboard() {
        return billboard;
    }

    public void billboard(BillboardConstraints constraints) {
        billboard = constraints;
        applyStyle();
    }

    public int textOpacity() {
        return textOpacity;
    }

    public void textOpacity(int opacity) {
        textOpacity = Math.clamp(opacity, 0, OPAQUE_TEXT);
        applyStyle();
    }

    public boolean seeThrough() {
        return seeThrough;
    }

    public void seeThrough(boolean value) {
        seeThrough = value;
        applyStyle();
    }

    public boolean textShadow() {
        return textShadow;
    }

    public void textShadow(boolean value) {
        textShadow = value;
        applyStyle();
    }

    public TextDisplayMeta.Alignment alignment() {
        return alignment;
    }

    public void alignment(TextDisplayMeta.Alignment value) {
        alignment = value;
        applyStyle();
    }

    private void applyStyle() {
        if (display == null) {
            return;
        }
        TextDisplayMeta meta = display.meta();
        meta.setBillboardRenderConstraints(billboard);
        meta.setBackgroundColor(background);
        meta.setTextOpacity((byte) textOpacity);
        meta.setSeeThrough(seeThrough);
        meta.setShadow(textShadow);
        meta.setAlignment(alignment);
    }

    private static <E extends Enum<E>> E enumOr(Class<E> type, String name, E fallback) {
        for (E constant : type.getEnumConstants()) {
            if (constant.name().equals(name)) {
                return constant;
            }
        }
        return fallback;
    }

    private void refresh() {
        if (display != null) {
            display.pushViewerText();
        }
    }

    /** Reconciles the entity with the lines, reused in place so there is no flicker. */
    private void render() {
        if (instance == null) {
            return;
        }
        if (lines.isEmpty()) {
            if (display != null) {
                display.remove();
                display = null;
            }
            onChange.run();
            return;
        }
        if (display == null) {
            display = new Display(this);
            // Without it the display falls to the owner's feet.
            display.setNoGravity(true);
            applyStyle();
        }
        display.perViewer = lines.stream().anyMatch(Placeholders::containsPlaceholder);
        if (display.perViewer) {
            // No shared text, so a client never flashes a literal %token% before its own packet lands.
            display.meta().setText(Component.empty());
            display.pushViewerText();
        } else {
            display.meta().setText(join(lines));
        }
        // The client centres lines on the entity, so lift by half the growth to keep the bottom line put.
        Pos pos = anchor.add(0, (lines.size() - 1) * LINE_HEIGHT / 2.0, 0);
        if (display.getInstance() == null) {
            display.setInstance(instance, pos);
        } else {
            display.teleport(pos);
        }
        onChange.run();
    }

    private static Component join(List<String> source) {
        return Component.join(JoinConfiguration.newlines(),
                source.stream().map(line -> line.isEmpty() ? Component.empty() : RichText.render(line)).toList());
    }

    /** A subclass so a viewer who was just sent the spawn packet can be sent their own resolved text. */
    private static final class Display extends Entity {

        private final Hologram hologram;
        private boolean perViewer;
        /** What each viewer was last sent, so the refresh loop only sends a line that changed. */
        private final Map<UUID, Component> sent = new ConcurrentHashMap<>();

        Display(Hologram hologram) {
            super(EntityType.TEXT_DISPLAY);
            this.hologram = hologram;
        }

        TextDisplayMeta meta() {
            return (TextDisplayMeta) getEntityMeta();
        }

        /** A VERTICAL label is tilted by its own pitch, and one riding a player gets their head pitch. Level it. */
        @Override
        protected void setPositionInternal(Pos newPosition, float headRotation) {
            boolean vertical = hologram.billboard == BillboardConstraints.VERTICAL;
            super.setPositionInternal(vertical ? newPosition.withPitch(0) : newPosition, headRotation);
        }

        void pushViewerText() {
            if (perViewer) {
                getViewers().forEach(viewer -> send(viewer, false));
            }
        }

        private void send(Player viewer, boolean always) {
            Component text = join(hologram.lines.stream().map(line -> Placeholders.setPlaceholders(viewer, line)).toList());
            Component before = sent.put(viewer.getUuid(), text);
            if (always || !text.equals(before)) {
                viewer.sendPacket(new EntityMetaDataPacket(getEntityId(),
                        Map.of(MetadataDef.TextDisplay.TEXT.index(), Metadata.Component(text))));
            }
        }

        @Override
        public void updateOldViewer(Player viewer) {
            super.updateOldViewer(viewer);
            sent.remove(viewer.getUuid());
        }

        @Override
        public void updateNewViewer(Player viewer) {
            super.updateNewViewer(viewer);
            if (perViewer) {
                send(viewer, true);
            }
        }
    }
}
