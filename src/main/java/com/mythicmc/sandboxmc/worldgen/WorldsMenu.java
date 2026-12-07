package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.region.ActionButton;
import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.menu.CloseButton;
import com.mythicmc.sandboxmc.permission.AdminMode;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorDef;
import com.mythicmc.sandboxmc.worldgen.gen.WorldInstance;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.Locale;

/**
 * {@code /worlds}: your own worlds, then the network worlds; admin mode lists everyone's. Right-click teleports,
 * left-click manages a world you may manage. The create tile shows how many of your PER_PLAYER worlds are used.
 */
public final class WorldsMenu extends ChestMenu {

    private final WorldStore worlds;
    private final MenuList<WorldInstance> list;
    private final Player viewer;

    public WorldsMenu(WorldStore worlds, Player viewer) {
        super(Strings.text("worldgen.worlds-menu.title"));
        this.worlds = worlds;
        this.viewer = viewer;
        this.list = new MenuList<WorldInstance>(this, ChestLayouts.INSIDE,
                world -> new ActionButton(() -> renderWorld(world), (p, click) -> onWorldClick(p, world, click)))
                .withSearch(w -> w.name == null ? w.id : w.name);
        setTitleFunction(p -> list.titleWithPages(MiniText.mm(Strings.text(p, "worldgen.worlds-menu.title"))));
    }

    public static void openFor(Player player, WorldStore worlds) {
        new WorldsMenu(worlds, player).open(player);
    }

    /** Rebuilt on every open: the listing and the create tile depend on the store, which changes under us. */
    public void open(Player player) {
        reload().display(player);
    }

    Player viewer() {
        return viewer;
    }

    @Override
    protected void registerButtons() {
        list.distribute(worlds.visibleTo(viewer), this::reg);
        reg(size.bottomCenter() - 2, new ActionButton(this::renderCreate, (p, click) -> openCreate(p)));
        reg(size.bottomCenter(), new CloseButton());
    }

    private ItemStack renderWorld(WorldInstance world) {
        GeneratorDef gen = worlds.generators().get(world.generatorId);
        Lore lore = new Lore();
        lore.add(Strings.text(viewer, "worldgen.worlds-menu.world.generator", "name", generatorName(viewer, gen)));
        if (!world.decorations.isEmpty()) {
            lore.add(Strings.text(viewer, "worldgen.worlds-menu.world.decorations", "count", world.decorations.size()));
        }
        lore.add(kindLine(viewer, world));
        lore.addEmpty();
        if (worlds.mayManage(viewer, world)) {
            lore.add(Strings.text(viewer, "worldgen.worlds-menu.world.teleport"));
            lore.add(Strings.text(viewer, "worldgen.worlds-menu.world.manage"));
        } else {
            lore.add(Strings.text(viewer, "worldgen.worlds-menu.world.teleport-only"));
        }
        return MenuStack.of(icon(gen), MiniText.mm(worldName(viewer, world, gen)), lore);
    }

    private void onWorldClick(Player player, WorldInstance world, ButtonClick click) {
        if (worlds.get(world.id) == null) {
            Sounds.fail(player);
            player.sendActionBar(Msg.plain(Msg.FAIL, Strings.text(player, "worldgen.worlds-menu.error.gone")));
            open(player);
            return;
        }
        if (!click.isRightClick() && worlds.mayManage(player, world)) {
            Sounds.click(player);
            new WorldManageMenu(worlds, world.id, this).open(player);
            return;
        }
        enter(player, worlds, world);
    }

    /** Shared with the manage menu: gate, load the world, then reconfigure the player into it. */
    static void enter(Player player, WorldStore worlds, WorldInstance world) {
        if (!worlds.mayEnter(player, world)) {
            Sounds.fail(player);
            player.sendActionBar(Msg.plain(Msg.FAIL, Strings.text(player, "worldgen.worlds-menu.error.no-entry")));
            return;
        }
        SandboxWorld live = worlds.open(world.id);
        if (live == null) {
            Sounds.fail(player);
            player.sendActionBar(Msg.plain(Msg.FAIL, Strings.text(player, "worldgen.worlds-menu.error.gone")));
            return;
        }
        player.closeInventory();
        Sounds.confirm(player);
        player.sendActionBar(Msg.plain(Msg.TELEPORT, Strings.text(player, "worldgen.worlds-menu.teleported",
                "world", MiniText.escape(displayName(world)))));
        WorldEntry.enter(player, live);
    }

    private ItemStack renderCreate() {
        Lore lore = new Lore();
        boolean admin = AdminMode.isActive(viewer);
        lore.wrap(Strings.text(viewer, admin ? "worldgen.worlds-menu.create.network-description"
                : "worldgen.worlds-menu.create.description"));
        lore.addEmpty();
        if (!admin) {
            lore.add(Strings.text(viewer, "worldgen.worlds-menu.create.count",
                    "count", worlds.ownedBy(viewer.getUuid()), "max", WorldStore.PER_PLAYER));
            lore.addEmpty();
        }
        lore.add(atCap(viewer)
                ? Strings.text(viewer, "worldgen.worlds-menu.create.at-cap", "max", WorldStore.PER_PLAYER)
                : Strings.text(viewer, "worldgen.worlds-menu.create.cta"));
        return MenuStack.of(Material.LIME_DYE, MiniText.mm(Strings.text(viewer, "worldgen.worlds-menu.create.name")), lore);
    }

    private void openCreate(Player player) {
        if (atCap(player)) {
            Sounds.fail(player);
            player.sendActionBar(Msg.plain(Msg.FAIL, Strings.text(player, "worldgen.worlds-menu.error.at-cap",
                    "max", WorldStore.PER_PLAYER)));
            return;
        }
        Sounds.click(player);
        new WorldCreateMenu(worlds, this).display(player);
    }

    boolean atCap(Player player) {
        return !AdminMode.isActive(player) && worlds.ownedBy(player.getUuid()) >= WorldStore.PER_PLAYER;
    }

    static String kindLine(Player viewer, WorldInstance world) {
        String kind = WorldStore.isOwner(viewer, world) ? "yours" : world.ownerUuid == null ? "network" : "player";
        return Strings.text(viewer, "worldgen.worlds-menu.world." + kind);
    }

    static String worldName(Player viewer, WorldInstance world, GeneratorDef gen) {
        return Strings.text(viewer, "worldgen.worlds-menu.world.name",
                "color", gen.themeColor, "name", MiniText.escape(displayName(world)));
    }

    static String displayName(WorldInstance world) {
        return world.name == null || world.name.isBlank() ? world.id : world.name;
    }

    static Material icon(GeneratorDef gen) {
        Material material = gen.iconKey == null ? null : Material.fromKey(gen.iconKey);
        return material == null ? Material.GRASS_BLOCK : material;
    }

    static String generatorName(Player viewer, GeneratorDef gen) {
        String key = "worldgen.generator." + gen.id + ".name";
        return MiniText.escape(Strings.has(key) ? Strings.text(viewer, key) : gen.name);
    }

    static String capitalize(String word) {
        if (word == null || word.isEmpty()) {
            return word;
        }
        return word.charAt(0) + word.substring(1).toLowerCase(Locale.ROOT);
    }

    static String modeName(Player player, String mode) {
        if (mode == null) return "";
        String key = "worldgen.mode." + mode.toLowerCase(Locale.ROOT);
        return Strings.has(key) ? Strings.text(player, key) : capitalize(mode);
    }

    @Override
    protected MenuGate gate() {
        return MenuGate.open("every player may create and manage their own worlds");
    }
}
