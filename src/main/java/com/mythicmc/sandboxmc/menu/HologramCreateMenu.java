package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.hologram.HologramEntity;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.perf.EntityLimits;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;
import net.minestom.server.item.Material;

final class HologramCreateMenu extends ChestMenu {

    HologramCreateMenu() {
        super(Strings.text("menu.hologram-create-menu.title"), ChestSize.FOUR);
    }

    void open(Player player) {
        display(player);
    }

    @Override
    protected void registerButtons() {
        reg(12, TileButton.any(MenuBar.tile(Material.NAME_TAG, Strings.text("menu.hologram-create-menu.blank.title"),
                        MenuBar.block("menu.hologram-create-menu.blank.desc", "",
                                Strings.text("menu.hologram-create-menu.click-to-create"))),
                HologramCreateMenu::createBlank));
        reg(14, TileButton.any(MenuBar.tile(Material.PLAYER_HEAD, Strings.text("menu.hologram-create-menu.leaderboard.title"),
                        MenuBar.block("menu.hologram-create-menu.leaderboard.desc", "",
                                Strings.text("menu.hologram-create-menu.click-to-choose-stat"))),
                HologramCreateMenu::openStatPick));
        reg(size.bottomCenter() - 1, TileButton.any(MenuBar.back(Strings.text("menu.hologram-create-menu.back")),
                HologramListMenu::openFor));
        reg(size.bottomCenter(), TileButton.any(MenuBar.close(), Player::closeInventory));
    }

    private static void createBlank(Player player) {
        Instance instance = player.getInstance();
        if (instance == null) {
            Sounds.fail(player);
            return;
        }
        if (EntityLimits.hologramsFull(instance)) {
            Sounds.fail(player);
            Msg.fail(player, Strings.text("menu.hologram-create-menu.limit", "max", EntityLimits.MAX_HOLOGRAMS));
            return;
        }
        HologramEntity holo = new HologramEntity();
        holo.hologram().setLines(Strings.lines("menu.hologram-create-menu.default-line"));
        holo.setInstance(instance, player.getPosition()).thenRun(holo::placeHologram);
        AuditLog.record(player, AuditAction.HOLOGRAM_CREATED, "New hologram", null);
        Sounds.success(player);
        Msg.changed(player, Msg.SUCCESS, "menu.hologram-create-menu.feedback.subject",
                "menu.hologram-create-menu.feedback.created");
        new HologramMenu(holo).open(player);
    }

    private static void openStatPick(Player player) {
        House house = SandboxServices.editableHouse(player, Capability.DECOR);
        if (house == null) {
            Sounds.fail(player);
            return;
        }
        StatsEditor.openHologramPick(player, house);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.DECOR);
    }
}
