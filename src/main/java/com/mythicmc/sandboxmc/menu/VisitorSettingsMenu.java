package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.particle.ParticleManager;
import com.mythicmc.sandboxmc.permission.VisitorMode;
import com.mythicmc.sandboxmc.session.VisitorTest;
import com.mythicmc.sandboxmc.stars.StarsMenu;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;

/** Close-only: a visiting player opens it straight from the star. */
public final class VisitorSettingsMenu extends ChestMenu {

    private static final int[][] LAYOUT = {{}, {13}, {12, 14}, {12, 13, 14}};

    private final Player viewer;

    private VisitorSettingsMenu(Player viewer) {
        super(Strings.text("menu.visitor-settings-menu.title"), ChestSize.FOUR);
        this.viewer = viewer;
    }

    public static void openFor(Player player) {
        new VisitorSettingsMenu(player).display(player);
    }

    @Override
    protected void registerButtons() {
        List<TileButton> tiles = new ArrayList<>(List.of(particlesTile(), starsTile()));
        // Offered only to a house manager or a player already previewing, so they always have a way out.
        if (VisitorMode.isActive(viewer) || SandboxServices.isHouseManager(viewer)) {
            tiles.add(previewTile());
        }
        int[] slots = LAYOUT[tiles.size()];
        for (int i = 0; i < slots.length; i++) {
            reg(slots[i], tiles.get(i));
        }
        reg(size.bottomCenter(), TileButton.any(MenuBar.close(), Player::closeInventory));
    }

    private TileButton particlesTile() {
        boolean on = ParticleManager.showOthers(viewer.getUuid());
        return TileButton.any(MenuBar.tile(on ? Material.ENDER_EYE : Material.ENDER_PEARL,
                Strings.text("menu.visitor-settings-menu.particles.title"),
                toggleLore("menu.visitor-settings-menu.particles.description", on)), player -> {
            boolean nowOn = !ParticleManager.showOthers(player.getUuid());
            ParticleManager.setShowOthers(player.getUuid(), nowOn);
            Msg.changed(player, nowOn ? Msg.SUCCESS : Msg.WARN, "menu.visitor-settings-menu.feedback.subject",
                    nowOn ? "menu.visitor-settings-menu.feedback.particles-on"
                            : "menu.visitor-settings-menu.feedback.particles-off");
            openFor(player);
        });
    }

    private TileButton starsTile() {
        House here = SandboxServices.houses().byInstance(viewer.getInstance());
        boolean own = here != null && here.owner().equals(viewer.getUuid());
        int balance = SandboxServices.stars() == null ? 0 : SandboxServices.stars().balanceOf(viewer.getUuid());
        return TileButton.any(MenuBar.tile(Material.NETHER_STAR, Strings.text("menu.visitor-settings-menu.stars.title"),
                MenuBar.lines(Strings.text("menu.visitor-settings-menu.stars.currency"),
                        Strings.text(own ? "menu.visitor-settings-menu.stars.own" : "menu.visitor-settings-menu.stars.visitor"),
                        "", Strings.text("menu.visitor-settings-menu.stars.balance", "balance", balance),
                        "", Strings.text("menu.visitor-settings-menu.stars.click"))), StarsMenu::openFor);
    }

    private TileButton previewTile() {
        return TileButton.any(MenuBar.tile(Material.LEATHER_BOOTS, Strings.text("menu.visitor-settings-menu.preview.title"),
                toggleLore("menu.visitor-settings-menu.preview.description", VisitorMode.isActive(viewer))), player -> {
            boolean now = VisitorTest.toggle(player);
            player.sendActionBar(now
                    ? Msg.plain(Msg.WARN, Strings.text("menu.visitor-settings-menu.toggle.off"))
                    : Msg.plain(Msg.SUCCESS, Strings.text("menu.visitor-settings-menu.toggle.on")));
            openFor(player);
        });
    }

    private static Lore toggleLore(String descriptionKey, boolean on) {
        return MenuBar.lines(Strings.lines(descriptionKey).toArray(String[]::new))
                .addEmpty()
                .add(Strings.text(on ? "menu.visitor-settings-menu.currently-on" : "menu.visitor-settings-menu.currently-off"))
                .addEmpty()
                .add(Strings.text("menu.visitor-settings-menu.click-toggle"));
    }

    @Override
    protected MenuGate gate() {
        return MenuGate.open("personal per-player settings, a guest's own view options");
    }
}
