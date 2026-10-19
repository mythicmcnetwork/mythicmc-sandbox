package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.hologram.HologramEntity;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.perf.EntityLimits;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.List;

public final class LeaderboardStatPickMenu extends ChestMenu {

    private final MenuList<String> list;
    private final List<String> keys;

    public static void openFor(Player player, House house) {
        List<String> keys = keysOf(house);
        if (keys.isEmpty()) {
            Sounds.fail(player);
            Msg.cant(player, Strings.text("menu.leaderboard-stat-pick-menu.no-stats"));
            return;
        }
        new LeaderboardStatPickMenu(keys, 0).display(player);
    }

    private LeaderboardStatPickMenu(List<String> keys, int page) {
        super(Strings.text("menu.leaderboard-stat-pick-menu.title"));
        this.list = new MenuList<>(this, ChestLayouts.INSIDE,
                key -> new StatTileButton(() -> renderKey(key), (p, c) -> onClick(p, key)));
        this.keys = keys;
    }

    private static List<String> keysOf(House house) {
        return SandboxServices.stats().keys(house).stream().sorted().toList();
    }

    @Override
    protected void registerButtons() {
        list.distribute(keys, this::reg);

        reg(size.bottomCenter() - 1, new StatTileButton(this::renderBack, (p, c) -> {
            new HologramCreateMenu().open(p);
        }));
        reg(size.bottomCenter(), new StatTileButton(MenuBar::close, (p, c) -> p.closeInventory()));
    }

    private ItemStack renderKey(String key) {
        Component name = MiniText.mm("<white>" + key);
        Lore lore = new Lore();
        lore.wrap(Strings.text("menu.leaderboard-stat-pick-menu.tile.description"));
        lore.addEmpty();
        lore.add(Strings.text("menu.leaderboard-stat-pick-menu.tile.cta"));
        return MenuStack.of(StatFormat.icon(key), name, lore);
    }

    private ItemStack renderBack() {
        Component name = MiniText.mm(Strings.text("menu.leaderboard-stat-pick-menu.back"));
        return MenuStack.of(Material.ARROW, name, new Lore());
    }

    private void onClick(Player player, String key) {
        Instance instance = player.getInstance();
        House house = SandboxServices.editableHouse(player, Capability.DECOR);
        if (instance == null || house == null) {
            Sounds.fail(player);
            return;
        }
        if (EntityLimits.hologramsFull(instance)) {
            Sounds.fail(player);
            Msg.fail(player, Strings.text("menu.leaderboard-stat-pick-menu.hologram-limit",
                    "limit", EntityLimits.MAX_HOLOGRAMS));
            return;
        }
        // Make sure the %stat_top_<n>_<key>% tokens exist so the hologram renders them per viewer.
        SandboxServices.stats().ensureRegistered(key);
        String color = LeaderboardHologramPreset.randomColor();
        HologramEntity holo = new HologramEntity();
        holo.hologram().setLines(LeaderboardHologramPreset.lines(key, color));
        holo.setInstance(instance, player.getPosition()).thenRun(holo::placeHologram);
        Sounds.success(player);
        Msg.changed(player, Msg.SUCCESS, "menu.leaderboard-stat-pick-menu.feedback.subject",
                "menu.leaderboard-stat-pick-menu.feedback.created", "key", MiniText.escape(key));
        new HologramMenu(holo).open(player);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
