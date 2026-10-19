package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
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
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;
import net.minestom.server.item.Material;

import java.util.List;

public final class HologramCreateMenu extends ChestMenu {

    private static final int SLOT_BLANK = 12;
    private static final int SLOT_LEADERBOARD = 14;

    public HologramCreateMenu() {
        super(Strings.text("menu.hologram-create-menu.title"), ChestSize.FOUR);
    }

    public void open(Player player) {
        display(player);
    }

    @Override
    protected void registerButtons() {
        List<String> blankDesc = Strings.lines("menu.hologram-create-menu.blank.desc");
        reg(SLOT_BLANK, new DecorTileButton(
                MenuStack.of(Material.NAME_TAG, MiniText.mm(Strings.text("menu.hologram-create-menu.blank.title")),
                        new Lore()
                                .add(blankDesc.get(0))
                                .add(blankDesc.get(1))
                                .addEmpty()
                                .add(Strings.text("menu.hologram-create-menu.click-to-create"))),
                HologramCreateMenu::createBlank));

        List<String> leaderboardDesc = Strings.lines("menu.hologram-create-menu.leaderboard.desc");
        reg(SLOT_LEADERBOARD, new DecorTileButton(
                MenuStack.of(Material.PLAYER_HEAD, MiniText.mm(Strings.text("menu.hologram-create-menu.leaderboard.title")),
                        new Lore()
                                .add(leaderboardDesc.get(0))
                                .add(leaderboardDesc.get(1))
                                .add(leaderboardDesc.get(2))
                                .addEmpty()
                                .add(Strings.text("menu.hologram-create-menu.click-to-choose-stat"))),
                HologramCreateMenu::openStatPick));

        reg(size.bottomCenter() - 1, new DecorTileButton(
                MenuBar.back(Strings.text("menu.hologram-create-menu.back")),
                HologramListMenu::openFor));

        reg(size.bottomCenter(), new DecorTileButton(
                MenuBar.close(),
                Player::closeInventory));
    }

    static void createBlank(Player player) {
        Instance instance = player.getInstance();
        if (instance == null) {
            Sounds.fail(player);
            return;
        }
        if (EntityLimits.hologramsFull(instance)) {
            Sounds.fail(player);
            Msg.fail(player, Strings.text("menu.hologram-create-menu.limit",
                    "max", EntityLimits.MAX_HOLOGRAMS));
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
        LeaderboardStatPickMenu.openFor(player, house);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.DECOR);
    }
}
