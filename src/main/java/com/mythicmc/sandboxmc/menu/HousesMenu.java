package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.builtin.StaticButton;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.house.HouseVisits;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.house.HouseSummary;
import com.mythicmc.sandboxmc.permission.AdminMode;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.core.text.Text;
import com.mythicmc.sandboxmc.util.Worlds;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class HousesMenu extends ChestMenu {

    // Slot N of the house maps to this GUI slot, centring slots 1-5 across the middle row (11-15).
    private static final int FIRST_SLOT = 10;
    private static final int CENTER = 13;

    private final HouseManager houses;
    private final UUID targetUuid;
    private final String targetName;
    private final List<HouseSummary> summaries;
    private final boolean adminBypass;
    // Precomputed at open time so the tile CTA matches the click gate.
    private final Set<Integer> enterableSlots;

    public HousesMenu(HouseManager houses, UUID targetUuid, String targetName, List<HouseSummary> summaries,
                      boolean adminBypass, Set<Integer> enterableSlots) {
        super(Strings.text("menu.houses-menu.title", "name", targetName), ChestSize.FOUR);
        this.houses = houses;
        this.targetUuid = targetUuid;
        this.targetName = targetName;
        this.summaries = summaries;
        this.adminBypass = adminBypass;
        this.enterableSlots = enterableSlots;
    }

    public void open(Player player) {
        display(player);
    }

    @Override
    protected void registerButtons() {
        if (summaries.isEmpty()) {
            Lore emptyLore = new Lore();
            Strings.lines("menu.houses-menu.empty.lore", "name", targetName).forEach(emptyLore::add);
            reg(CENTER, new StaticButton(MenuStack.of(Material.BARRIER,
                    MiniText.mm(Strings.text("menu.houses-menu.empty.name")),
                    emptyLore)));
        } else {
            for (HouseSummary summary : summaries) {
                reg(FIRST_SLOT + summary.slot(), new HouseTileButton(
                        tile(summary, enterableSlots.contains(summary.slot())),
                        p -> visit(p, summary)));
            }
        }

        reg(size.bottomCenter(), new HouseTileButton(
                MenuStack.of(Material.BARRIER, MiniText.mm(Strings.text("menu.houses-menu.close")),
                        new Lore()),
                Player::closeInventory));
    }

    private static ItemStack tile(HouseSummary summary, boolean visitable) {
        Lore lore = new Lore()
                .add(Strings.text("menu.houses-menu.tile.slot", "slot", summary.slot()))
                .addEmpty();
        if (visitable) {
            lore.add(Strings.text("menu.houses-menu.tile.visit-cta"));
        } else {
            lore.add(Strings.text("menu.houses-menu.tile.blocked"));
        }
        return MenuStack.of(summary.icon()).hideFlags()
                .name(Text.color("#A9E8FF" + summary.name()))
                .lore(lore)
                .build();
    }

    private void visit(Player player, HouseSummary summary) {
        if (targetUuid == null) {
            return;
        }
        // Re-check the gate live: an invite may have expired, and admin mode is re-read live.
        boolean adminBypass = this.adminBypass || AdminMode.isActive(player);
        if (!houses.canEnter(targetUuid, summary.slot(), player.getUuid(), adminBypass)) {
            Msg.cant(player, Strings.text("menu.houses-menu.visit.not-public"));
            return;
        }
        HouseVisits.prepare(player, houses, targetUuid, summary.slot(), house -> {
            if (!houses.canEnter(targetUuid, summary.slot(), player.getUuid(),
                    this.adminBypass || AdminMode.isActive(player))) {
                Msg.cant(player, Strings.text("menu.houses-menu.visit.not-public"));
                return;
            }
            // Spam-click on the sandbox just entered: close and do nothing so the teleport and owner ping don't re-
            // fire.
            if (player.getInstance() == house.instance()) {
                player.closeInventory();
                return;
            }

            Worlds.send(player, house.instance(), house.arrival(player, house.visitorSpawn()));
            player.closeInventory();
            Msg.teleport(player, Strings.text("menu.houses-menu.visit.now-visiting", "name", targetName));
        });
    }

    @Override
    protected MenuGate gate() {
        return MenuGate.open("the /visit picker, it only lists sandboxes the viewer may already enter");
    }
}
