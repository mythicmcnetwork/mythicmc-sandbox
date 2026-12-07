package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.Cta;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.text.Text;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.house.HouseVisits;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.house.HouseSummary;
import com.mythicmc.sandboxmc.house.LastHouseStore;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.util.Worlds;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class MySandboxesMenu extends ChestMenu {

    private static final int FIRST_SLOT = 10;

    private final HouseManager houses;
    private final Map<Integer, HouseSummary> bySlot;

    private MySandboxesMenu(HouseManager houses, List<HouseSummary> summaries) {
        super(Strings.text("menu.my-sandboxes-menu.title"), ChestSize.FOUR);
        this.houses = houses;
        this.bySlot = new HashMap<>();
        for (HouseSummary summary : summaries) {
            bySlot.put(summary.slot(), summary);
        }
    }

    /**
     * Reads the slot list fresh so every reopen shows current state; five small settings files, so allowed on the tick
     * unlike the /browse scans.
     */
    public static void openFor(Player player) {
        HouseManager houses = SandboxServices.houses();
        new MySandboxesMenu(houses, houses.listHouses(player.getUuid())).display(player);
    }

    @Override
    protected void registerButtons() {
        for (int slot = 1; slot <= HouseManager.MAX_SLOTS; slot++) {
            int at = slot;
            HouseSummary summary = bySlot.get(at);
            reg(FIRST_SLOT + at, summary == null
                    ? TileButton.any(emptyTile(at), p -> enter(p, at, true))
                    : TileButton.live(() -> tile(summary), (p, click) -> {
                        if (click.isRightClick()) {
                            SandboxManageMenu.openFor(p, at);
                        } else {
                            enter(p, at, false);
                        }
                    }));
        }

        reg(size.bottomCenter(), TileButton.any(MenuBar.close(), Player::closeInventory));
    }

    private static ItemStack tile(HouseSummary summary) {
        Lore lore = MenuBar.lines(Strings.text("menu.my-sandboxes-menu.slot-label", "slot", summary.slot()),
                Strings.text("menu.my-sandboxes-menu.tile.status",
                        "color", SandboxManageMenu.publishColor(summary.publish()),
                        "label", SandboxManageMenu.publishLabel(summary.publish())), "",
                Cta.right(Strings.text("menu.my-sandboxes-menu.tile.manage-cta")),
                Cta.left(Strings.text("menu.my-sandboxes-menu.tile.enter-cta")));
        return MenuStack.of(summary.icon()).hideFlags()
                .name(Text.color("#A9E8FF" + summary.name()))
                .lore(lore)
                .build();
    }

    private static ItemStack emptyTile(int slot) {
        return MenuBar.tile(Material.GRASS_BLOCK, Strings.text("menu.my-sandboxes-menu.empty.name"),
                MenuBar.lines(Strings.text("menu.my-sandboxes-menu.slot-label", "slot", slot), "",
                        Strings.text("menu.my-sandboxes-menu.empty.description"), "",
                        Strings.text("menu.my-sandboxes-menu.empty.cta")));
    }

    private void enter(Player player, int slot, boolean created) {
        HouseVisits.prepare(player, houses, player.getUuid(), slot, house -> {
            // Already standing in it: close and do nothing, or the teleport and its greeting re-fire on every click.
            if (player.getInstance() == house.instance()) {
                player.closeInventory();
                return;
            }
            if (created) {
                Sounds.success(player);
                Msg.changed(player, Msg.SUCCESS, SandboxManageMenu.FEEDBACK_SUBJECT,
                        "menu.sandbox-manage-menu.feedback.created", "slot", slot);
            }
            Worlds.send(player, house.instance(), house.arrival(player, house.worldSpawn()));
            player.closeInventory();
            LastHouseStore lastHouses = SandboxServices.lastHouses();
            if (lastHouses != null) {
                lastHouses.set(player.getUuid(), slot);
            }
            Msg.teleport(player, Strings.text("menu.my-sandboxes-menu.welcome", "slot", slot));
        });
    }

    @Override
    protected MenuGate gate() {
        // Open on purpose: lists the viewer's own sandboxes even inside somebody else's, when /sandbox is used to get
        // home.
        return MenuGate.open("the /sandbox picker, it only ever lists the viewer's own sandboxes");
    }
}
