package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.region.ActionButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.builtin.GoBackButton;
import com.mythicmc.sandboxmc.core.gui.builtin.StaticButton;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.menu.ConfirmMenu;
import com.mythicmc.sandboxmc.permission.AdminMode;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorDef;
import com.mythicmc.sandboxmc.worldgen.gen.WorldInstance;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.function.Consumer;

/**
 * Owner or admin mode: teleport, reseed and delete. Decorations and Apply Changes are staff tools (admin mode). A
 * reseed or apply on a loaded world rebuilds it live; WorldStore moves anyone inside into the fresh instance.
 */
public final class WorldManageMenu extends ChestMenu {

    private static final int SLOT_INFO = 13;
    private static final int SLOT_DECORATIONS = 21;
    private static final int SLOT_APPLY = 23;
    private static final int SLOT_TELEPORT = 29;
    private static final int SLOT_RESEED = 31;
    private static final int SLOT_DELETE = 33;

    private final WorldStore worlds;
    private final String worldId;
    private final WorldsMenu parent;
    private final Player viewer;

    public WorldManageMenu(WorldStore worlds, String worldId, WorldsMenu parent) {
        super(Strings.text("worldgen.world-manage-menu.title"));
        this.worlds = worlds;
        this.worldId = worldId;
        this.parent = parent;
        this.viewer = parent.viewer();
    }

    public void open(Player player) {
        reload().display(player);
    }

    @Override
    protected void registerButtons() {
        reg(size.bottomCenter(), new GoBackButton(parent).withReloadOnClick(true));
        WorldInstance world = worlds.get(worldId);
        if (world == null) {
            return;
        }
        reg(SLOT_INFO, new StaticButton(info(world)));
        reg(SLOT_TELEPORT, tile(Material.ENDER_PEARL, "teleport", p -> WorldsMenu.enter(p, worlds, world)));
        reg(SLOT_RESEED, tile(Material.WHEAT_SEEDS, "reseed", p -> confirmReseed(p, world)));
        reg(SLOT_DELETE, tile(Material.TNT, "delete", p -> confirmDelete(p, world)));
        if (AdminMode.isActive(viewer)) {
            reg(SLOT_DECORATIONS, tile(Material.OAK_SAPLING, "decorations", p -> {
                Sounds.click(p);
                new WorldDecorationsMenu(worlds, worldId, p, 0).open(p);
            }));
            reg(SLOT_APPLY, tile(Material.ANVIL, "apply", this::applyChanges));
        }
    }

    private ItemStack info(WorldInstance world) {
        GeneratorDef gen = worlds.generators().get(world.generatorId);
        Lore lore = new Lore();
        lore.add(Strings.text(viewer, "worldgen.world-manage-menu.info.generator", "name", WorldsMenu.generatorName(viewer, gen)));
        lore.add(Strings.text(viewer, "worldgen.world-manage-menu.info.terrain",
                "mode", WorldsMenu.modeName(viewer, gen.terrain.mode().name())));
        lore.add(Strings.text(viewer, "worldgen.world-manage-menu.info.seed", "seed", world.seed));
        if (!world.decorations.isEmpty()) {
            lore.add(Strings.text(viewer, "worldgen.world-manage-menu.info.decorations", "count", world.decorations.size()));
        }
        // Edits are only counted while the world is loaded; reading the diff file just for a tooltip is not worth it.
        SandboxWorld live = worlds.loaded(worldId);
        if (live != null) {
            lore.add(Strings.text(viewer, "worldgen.world-manage-menu.info.edits", "count", live.editCount()));
        }
        lore.add(WorldsMenu.kindLine(viewer, world));
        return MenuStack.of(WorldsMenu.icon(gen), MiniText.mm(WorldsMenu.worldName(viewer, world, gen)), lore);
    }

    private ActionButton tile(Material icon, String key, Consumer<Player> action) {
        String base = "worldgen.world-manage-menu." + key;
        return new ActionButton(() -> {
            Lore lore = new Lore();
            lore.wrap(Strings.text(viewer, base + ".description"));
            lore.addEmpty();
            lore.add(Strings.text(viewer, base + ".cta"));
            return MenuStack.of(icon, MiniText.mm(Strings.text(viewer, base + ".name")), lore);
        }, (p, click) -> action.accept(p));
    }

    private void confirmReseed(Player player, WorldInstance world) {
        Sounds.click(player);
        String name = MiniText.escape(WorldsMenu.displayName(world));
        new ConfirmMenu(Strings.text(player, "worldgen.world-manage-menu.confirm-reseed.title"), Material.WHEAT_SEEDS,
                Strings.text(player, "worldgen.world-manage-menu.confirm-reseed.name", "world", name),
                new Lore().wrap(Strings.text(player, "worldgen.world-manage-menu.confirm-reseed.description")),
                p -> {
                    if (!worlds.mayManage(p, world) || !worlds.reseed(worldId, System.nanoTime())) {
                        fail(p);
                        return;
                    }
                    Sounds.success(p);
                    p.sendActionBar(Msg.plain(Msg.SUCCESS, Strings.text(p, "worldgen.world-manage-menu.reseeded")));
                    Msg.changed(p, Msg.SUCCESS, "worldgen.world-manage-menu.feedback.subject",
                            "worldgen.world-manage-menu.feedback.reseeded", "world", name);
                    open(p);
                }, this::back).withGate(gate()).open(player);
    }

    private void confirmDelete(Player player, WorldInstance world) {
        Sounds.click(player);
        String name = MiniText.escape(WorldsMenu.displayName(world));
        new ConfirmMenu(Strings.text(player, "worldgen.world-manage-menu.confirm-delete.title"), Material.TNT,
                Strings.text(player, "worldgen.world-manage-menu.confirm-delete.name", "world", name),
                new Lore().wrap(Strings.text(player, "worldgen.world-manage-menu.confirm-delete.description")),
                p -> {
                    if (!worlds.mayManage(p, world) || !worlds.delete(worldId)) {
                        fail(p);
                        return;
                    }
                    Sounds.success(p);
                    p.sendActionBar(Msg.plain(Msg.SUCCESS, Strings.text(p, "worldgen.world-manage-menu.deleted")));
                    Msg.changed(p, Msg.WARN, "worldgen.world-manage-menu.feedback.subject",
                            "worldgen.world-manage-menu.feedback.deleted", "world", name);
                    parent.open(p);
                }, this::back).withGate(gate()).open(player);
    }

    private void applyChanges(Player player) {
        if (!worlds.applyLive(worldId)) {
            fail(player);
            return;
        }
        Sounds.success(player);
        player.sendActionBar(Msg.plain(Msg.SUCCESS, Strings.text(player, "worldgen.world-manage-menu.applied")));
        WorldInstance applied = worlds.get(worldId);
        Msg.changed(player, Msg.SUCCESS, "worldgen.world-manage-menu.feedback.subject",
                "worldgen.world-manage-menu.feedback.applied",
                "world", MiniText.escape(applied == null ? worldId : WorldsMenu.displayName(applied)));
        open(player);
    }

    private void fail(Player player) {
        Sounds.fail(player);
        player.sendActionBar(Msg.plain(Msg.FAIL, Strings.text(player, "worldgen.worlds-menu.error.gone")));
        parent.open(player);
    }

    private void back(Player player) {
        Sounds.click(player);
        open(player);
    }

    @Override
    protected MenuGate gate() {
        return MenuGate.custom("only the world's owner, or staff in admin mode, manage a world",
                Strings.text("worldgen.world-manage-menu.error.not-yours"),
                player -> {
                    WorldInstance world = worlds.get(worldId);
                    return world != null && worlds.mayManage(player, world);
                });
    }
}
