package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.bounds.WorldBounds;
import com.mythicmc.sandboxmc.bounds.WorldBoundsService;
import com.mythicmc.sandboxmc.npc.Npc;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.function.Consumer;

/**
 * Shared by NpcEditMenu and HologramMenu. Coordinates are bounded by the world's registered {@link WorldBounds} and clamped through
 * {@link WorldBoundsService#clamp}; yaw and pitch use Minecraft's own range. The owning menu supplies how to apply the move, since an
 * NPC re-anchors its label and a hologram re-places its line stack.
 */
public final class LocationMenu extends ChestMenu {

    // Minecraft's own limits, a backstop for an instance with no registered bounds.
    private static final double HORIZONTAL_LIMIT = 30_000_000;
    private static final double VERTICAL_LIMIT = 20_000_000;

    private final String subject;
    private final Entity entity;
    private final Consumer<Pos> move;
    private final Consumer<Player> back;
    private final String backLabel;
    private final Capability capability;

    /**
     * {@code capability} is passed in, not assumed: NPCS for NPCs, DECOR for holograms; a shared gate would widen both.
     */
    public LocationMenu(String subject, Entity entity, Consumer<Pos> move, Capability capability,
                        String backLabel, Consumer<Player> back) {
        super(Strings.text("menu.location-menu.title"), ChestSize.FOUR);
        this.subject = subject;
        this.entity = entity;
        this.move = move;
        this.capability = capability;
        this.backLabel = backLabel;
        this.back = back;
    }

    public void open(Player player) {
        display(player);
    }

    @Override
    protected void registerButtons() {
        reg(11, new DecorTileButton(axisTile(Axis.X), player -> promptAxis(player, Axis.X)));
        reg(12, new DecorTileButton(axisTile(Axis.Y), player -> promptAxis(player, Axis.Y)));
        reg(13, new DecorTileButton(axisTile(Axis.Z), player -> promptAxis(player, Axis.Z)));

        reg(15, new DecorTileButton(turnTile(Turn.YAW), player -> promptTurn(player, Turn.YAW)));
        reg(16, new DecorTileButton(turnTile(Turn.PITCH), player -> promptTurn(player, Turn.PITCH)));

        reg(size.bottomCenter() - 1, new DecorTileButton(
                MenuBar.back(backLabel),
                back::accept));

        reg(size.bottomCenter(), new DecorTileButton(
                MenuBar.close(),
                Player::closeInventory));
    }

    private enum Axis {
        X(Strings.text("menu.location-menu.axis.x.label"), "#F0746E",
                Strings.text("menu.location-menu.direction.east-west")),
        Y(Strings.text("menu.location-menu.axis.y.label"), "#7EE07E",
                Strings.text("menu.location-menu.direction.up-down")),
        Z(Strings.text("menu.location-menu.axis.z.label"), "#6E9CF0",
                Strings.text("menu.location-menu.direction.north-south"));

        private final String label;
        private final String colour;
        private final String direction;

        Axis(String label, String colour, String direction) {
            this.label = label;
            this.colour = colour;
            this.direction = direction;
        }

        double of(Pos pos) {
            return switch (this) {
                case X -> pos.x();
                case Y -> pos.y();
                case Z -> pos.z();
            };
        }

        Pos with(Pos pos, double value) {
            return switch (this) {
                case X -> pos.withCoord(value, pos.y(), pos.z());
                case Y -> pos.withCoord(pos.x(), value, pos.z());
                case Z -> pos.withCoord(pos.x(), pos.y(), value);
            };
        }

        double min(WorldBounds bounds) {
            return switch (this) {
                case X -> bounds.minX();
                case Y -> bounds.minY();
                case Z -> bounds.minZ();
            };
        }

        double max(WorldBounds bounds) {
            return switch (this) {
                case X -> bounds.maxX();
                case Y -> bounds.maxY();
                case Z -> bounds.maxZ();
            };
        }

        double limit() {
            return this == Y ? VERTICAL_LIMIT : HORIZONTAL_LIMIT;
        }
    }

    private enum Turn {
        YAW(Strings.text("menu.location-menu.turn.yaw.label"), "#E8C07D", Material.COMPASS, -180, 180,
                Strings.text("menu.location-menu.direction.left-right"),
                Strings.text("menu.location-menu.turn.yaw.hint")),
        PITCH(Strings.text("menu.location-menu.turn.pitch.label"), "#9B8BFD", Material.SPYGLASS, -90, 90,
                Strings.text("menu.location-menu.direction.up-down"),
                Strings.text("menu.location-menu.turn.pitch.hint"));

        private final String label;
        private final String colour;
        private final Material icon;
        private final double min;
        private final double max;
        private final String direction;
        private final String hint;

        Turn(String label, String colour, Material icon, double min, double max, String direction,
             String hint) {
            this.label = label;
            this.colour = colour;
            this.icon = icon;
            this.min = min;
            this.max = max;
            this.direction = direction;
            this.hint = hint;
        }

        double of(Pos pos) {
            return this == YAW ? pos.yaw() : pos.pitch();
        }

        Pos with(Pos pos, double value) {
            return this == YAW ? pos.withYaw((float) value) : pos.withPitch((float) value);
        }
    }

    private ItemStack turnTile(Turn turn) {
        Pos pos = entity.getPosition();
        Lore lore = new Lore()
                .add(Strings.text("menu.location-menu.tile.description", "subject", subject,
                        "direction", turn.direction))
                .addEmpty()
                .add("<" + turn.colour + ">" + turn.label + " <white>" + round(turn.of(pos)))
                .add(Strings.text("menu.location-menu.range", "min", round(turn.min), "max", round(turn.max)))
                .add(turn.hint);
        // An NPC that watches players rewrites both angles every few ticks within 8 blocks; say so on the tile.
        if (entity instanceof Npc npc && npc.lookAtPlayer()) {
            lore.addEmpty();
            Strings.lines("menu.location-menu.turn-tile.look-at-player").forEach(lore::add);
        }
        lore.addEmpty().add(Strings.text("menu.location-menu.type-new-cta", "label", turn.label));
        return MenuStack.of(turn.icon, MiniText.mm("<" + turn.colour + ">" + turn.label), lore);
    }

    private void promptTurn(Player player, Turn turn) {
        Pos current = entity.getPosition();
        Editors.promptDouble(player, turn.label, snap(turn.of(current)), turn.min, turn.max,
                typed -> {
                    move.accept(turn.with(current, typed));
                    Msg.changed(player, Msg.SUCCESS, "menu.location-menu.feedback.subject",
                            "menu.location-menu.feedback.turned", "subject", subject,
                            "label", turn.label.toLowerCase(), "value", round(typed));
                },
                // Next-tick reopen like an axis: the teleport can settle a tick late.
                () -> player.scheduler().scheduleNextTick(() ->
                        new LocationMenu(subject, entity, move, capability, backLabel, back).open(player)));
    }

    private ItemStack axisTile(Axis axis) {
        Pos pos = entity.getPosition();
        WorldBounds bounds = bounds();
        Lore lore = new Lore()
                .add(Strings.text("menu.location-menu.axis-tile.description", "subject", subject,
                        "direction", axis.direction))
                .addEmpty()
                .add("<" + axis.colour + ">" + axis.label + " <white>" + round(axis.of(pos)));
        if (bounds != null) {
            lore.add(Strings.text("menu.location-menu.range",
                    "min", round(axis.min(bounds)), "max", round(axis.max(bounds))));
        }
        lore.addEmpty()
                .add(Strings.text("menu.location-menu.type-new-cta", "label", axis.label));
        return MenuStack.of(Material.PAPER,
                MiniText.mm("<" + axis.colour + ">"
                        + Strings.text("menu.location-menu.axis-tile.name", "label", axis.label)),
                lore);
    }

    private void promptAxis(Player player, Axis axis) {
        Pos current = entity.getPosition();
        WorldBounds bounds = bounds();
        double min = bounds == null ? -axis.limit() : axis.min(bounds);
        double max = bounds == null ? axis.limit() : axis.max(bounds);
        // Prefill the rounded value (one decimal, like the tile): the raw double carries a whole fraction nobody wants
        // to edit.
        Editors.promptDouble(player, axis.label, snap(axis.of(current)), min, max,
                typed -> {
                    // Clamp the whole position against the plot; the prompt only bounded the typed axis.
                    Pos target = WorldBoundsService.clamp(entity.getInstance(), axis.with(current, typed));
                    move.accept(target);
                    Msg.changed(player, Msg.SUCCESS, "menu.location-menu.feedback.subject",
                            "menu.location-menu.feedback.moved", "subject", subject,
                            "x", round(target.x()), "y", round(target.y()), "z", round(target.z()));
                },
                // Next tick: a teleport can settle a tick late, and reopening now would rebuild the tiles from the old
                // position.
                () -> player.scheduler().scheduleNextTick(() ->
                        new LocationMenu(subject, entity, move, capability, backLabel, back).open(player)));
    }

    private WorldBounds bounds() {
        Instance instance = entity.getInstance();
        return instance == null ? null : WorldBoundsService.boundsOf(instance);
    }

    private static double snap(double value) {
        return Math.round(value * 10.0) / 10.0;
    }

    private static String round(double value) {
        return String.format("%.1f", value);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(capability);
    }
}
