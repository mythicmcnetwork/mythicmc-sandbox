package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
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

import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.ToDoubleFunction;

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
        for (int i = 0; i < AXES.size(); i++) {
            Axis axis = AXES.get(i);
            reg(11 + i, TileButton.any(axisTile(axis), player -> promptAxis(player, axis)));
        }
        reg(15, TileButton.any(turnTile(YAW), player -> promptTurn(player, YAW)));
        reg(16, TileButton.any(turnTile(PITCH), player -> promptTurn(player, PITCH)));
        reg(size.bottomCenter() - 1, TileButton.any(MenuBar.back(backLabel), back));
        reg(size.bottomCenter(), TileButton.any(MenuBar.close(), Player::closeInventory));
    }

    private record Axis(String label, String colour, String direction, ToDoubleFunction<Pos> of,
                        BiFunction<Pos, Double, Pos> with, ToDoubleFunction<WorldBounds> min,
                        ToDoubleFunction<WorldBounds> max, double limit) {
    }

    private static final List<Axis> AXES = List.of(
            new Axis(Strings.text("menu.location-menu.axis.x.label"), "#F0746E",
                    Strings.text("menu.location-menu.direction.east-west"), Pos::x,
                    (pos, v) -> pos.withCoord(v, pos.y(), pos.z()), WorldBounds::minX, WorldBounds::maxX, HORIZONTAL_LIMIT),
            new Axis(Strings.text("menu.location-menu.axis.y.label"), "#7EE07E",
                    Strings.text("menu.location-menu.direction.up-down"), Pos::y,
                    (pos, v) -> pos.withCoord(pos.x(), v, pos.z()), WorldBounds::minY, WorldBounds::maxY, VERTICAL_LIMIT),
            new Axis(Strings.text("menu.location-menu.axis.z.label"), "#6E9CF0",
                    Strings.text("menu.location-menu.direction.north-south"), Pos::z,
                    (pos, v) -> pos.withCoord(pos.x(), pos.y(), v), WorldBounds::minZ, WorldBounds::maxZ, HORIZONTAL_LIMIT));

    private record Turn(String label, String colour, Material icon, double min, double max, String direction,
                        String hint, ToDoubleFunction<Pos> of, BiFunction<Pos, Double, Pos> with) {
    }

    private static final Turn YAW = new Turn(Strings.text("menu.location-menu.turn.yaw.label"), "#E8C07D",
            Material.COMPASS, -180, 180, Strings.text("menu.location-menu.direction.left-right"),
            Strings.text("menu.location-menu.turn.yaw.hint"), Pos::yaw, (pos, v) -> pos.withYaw(v.floatValue()));
    private static final Turn PITCH = new Turn(Strings.text("menu.location-menu.turn.pitch.label"), "#9B8BFD",
            Material.SPYGLASS, -90, 90, Strings.text("menu.location-menu.direction.up-down"),
            Strings.text("menu.location-menu.turn.pitch.hint"), Pos::pitch, (pos, v) -> pos.withPitch(v.floatValue()));

    private ItemStack turnTile(Turn turn) {
        Lore lore = MenuBar.lines(Strings.text("menu.location-menu.tile.description", "subject", subject,
                        "direction", turn.direction()), "",
                "<" + turn.colour() + ">" + turn.label() + " <white>" + round(turn.of().applyAsDouble(entity.getPosition())),
                Strings.text("menu.location-menu.range", "min", round(turn.min()), "max", round(turn.max())),
                turn.hint());
        // An NPC that watches players rewrites both angles every few ticks within 8 blocks; say so on the tile.
        if (entity instanceof Npc npc && npc.lookAtPlayer()) {
            lore.addEmpty().add(MenuBar.block("menu.location-menu.turn-tile.look-at-player"));
        }
        lore.addEmpty().add(Strings.text("menu.location-menu.type-new-cta", "label", turn.label()));
        return MenuBar.tile(turn.icon(), "<" + turn.colour() + ">" + turn.label(), lore);
    }

    private void promptTurn(Player player, Turn turn) {
        Pos current = entity.getPosition();
        Editors.promptDouble(player, turn.label(), snap(turn.of().applyAsDouble(current)), turn.min(), turn.max(),
                typed -> {
                    move.accept(turn.with().apply(current, typed));
                    Msg.changed(player, Msg.SUCCESS, "menu.location-menu.feedback.subject",
                            "menu.location-menu.feedback.turned", "subject", subject,
                            "label", turn.label().toLowerCase(), "value", round(typed));
                },
                () -> reopenNextTick(player));
    }

    private ItemStack axisTile(Axis axis) {
        WorldBounds bounds = bounds();
        Lore lore = MenuBar.lines(Strings.text("menu.location-menu.axis-tile.description", "subject", subject,
                        "direction", axis.direction()), "",
                "<" + axis.colour() + ">" + axis.label() + " <white>" + round(axis.of().applyAsDouble(entity.getPosition())));
        if (bounds != null) {
            lore.add(Strings.text("menu.location-menu.range",
                    "min", round(axis.min().applyAsDouble(bounds)), "max", round(axis.max().applyAsDouble(bounds))));
        }
        lore.addEmpty().add(Strings.text("menu.location-menu.type-new-cta", "label", axis.label()));
        return MenuBar.tile(Material.PAPER,
                "<" + axis.colour() + ">" + Strings.text("menu.location-menu.axis-tile.name", "label", axis.label()), lore);
    }

    private void promptAxis(Player player, Axis axis) {
        Pos current = entity.getPosition();
        WorldBounds bounds = bounds();
        double min = bounds == null ? -axis.limit() : axis.min().applyAsDouble(bounds);
        double max = bounds == null ? axis.limit() : axis.max().applyAsDouble(bounds);
        // Prefill the rounded value (one decimal, like the tile): the raw double carries a whole fraction nobody wants
        // to edit.
        Editors.promptDouble(player, axis.label(), snap(axis.of().applyAsDouble(current)), min, max,
                typed -> {
                    // Clamp the whole position against the plot; the prompt only bounded the typed axis.
                    Pos target = WorldBoundsService.clamp(entity.getInstance(), axis.with().apply(current, typed));
                    move.accept(target);
                    Msg.changed(player, Msg.SUCCESS, "menu.location-menu.feedback.subject",
                            "menu.location-menu.feedback.moved", "subject", subject,
                            "x", round(target.x()), "y", round(target.y()), "z", round(target.z()));
                },
                () -> reopenNextTick(player));
    }

    /** Next tick: a teleport can settle a tick late, and reopening now would rebuild the tiles from the old position. */
    private void reopenNextTick(Player player) {
        player.scheduler().scheduleNextTick(() ->
                new LocationMenu(subject, entity, move, capability, backLabel, back).open(player));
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
