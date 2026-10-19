package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.particle.ParticleManager;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.permission.VisitorMode;
import com.mythicmc.sandboxmc.session.VisitorTest;
import com.mythicmc.sandboxmc.stars.StarsMenu;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** {@code back} null means close-only (a visiting player opened it straight from the star). */
public final class VisitorSettingsMenu extends ChestMenu {

    private static final int[][] LAYOUT = {{}, {13}, {12, 14}, {12, 13, 14}};

    private final Consumer<Player> back;
    private Player viewer;

    public VisitorSettingsMenu(Consumer<Player> back) {
        super(Strings.text("menu.visitor-settings-menu.title"), ChestSize.FOUR);
        this.back = back;
    }

    public static void openFor(Player player) {
        new VisitorSettingsMenu(null).open(player);
    }

    public void open(Player player) {
        this.viewer = player;
        reload().display(player);
    }

    @Override
    protected void registerButtons() {
        List<ItemStack> icons = new ArrayList<>();
        List<Consumer<Player>> actions = new ArrayList<>();

        icons.add(showParticlesTile(viewer));
        actions.add(this::toggleShowParticles);
        icons.add(starsTile(viewer));
        actions.add(this::openStars);
        if (showsVisitorMode(viewer)) {
            icons.add(visitorModeTile(viewer));
            actions.add(this::toggleVisitorMode);
        }

        int[] slots = LAYOUT[icons.size()];
        for (int i = 0; i < slots.length; i++) {
            reg(slots[i], new HouseTileButton(icons.get(i), actions.get(i)));
        }

        if (back != null) {
            reg(size.bottomCenter() - 1, new HouseTileButton(
                    MenuStack.of(Material.ARROW, MiniText.mm(Strings.text("menu.visitor-settings-menu.back")), new Lore()),
                    p -> {
                        back.accept(p);
                    }));
        }
        reg(size.bottomCenter(), new HouseTileButton(
                MenuStack.of(Material.BARRIER, MiniText.mm(Strings.text("menu.visitor-settings-menu.close")),
                        new Lore()),
                Player::closeInventory));
    }

    private ItemStack showParticlesTile(Player player) {
        boolean on = ParticleManager.showOthers(player.getUuid());
        Lore lore = new Lore();
        for (String line : Strings.lines("menu.visitor-settings-menu.particles.description")) {
            lore.add(line);
        }
        lore.addEmpty()
                .add(Strings.text(on ? "menu.visitor-settings-menu.currently-on" : "menu.visitor-settings-menu.currently-off"))
                .addEmpty()
                .add(Strings.text("menu.visitor-settings-menu.click-toggle"));
        return MenuStack.of(on ? Material.ENDER_EYE : Material.ENDER_PEARL,
                MiniText.mm(Strings.text("menu.visitor-settings-menu.particles.title")),
                lore);
    }

    private void toggleShowParticles(Player player) {
        boolean nowOn = !ParticleManager.showOthers(player.getUuid());
        ParticleManager.setShowOthers(player.getUuid(), nowOn);
        Msg.changed(player, nowOn ? Msg.SUCCESS : Msg.WARN, "menu.visitor-settings-menu.feedback.subject",
                nowOn ? "menu.visitor-settings-menu.feedback.particles-on"
                        : "menu.visitor-settings-menu.feedback.particles-off");
        open(player);
    }

    private ItemStack starsTile(Player player) {
        House here = SandboxServices.houses().byInstance(player.getInstance());
        boolean own = here != null && here.owner().equals(player.getUuid());
        int balance = SandboxServices.stars() == null ? 0 : SandboxServices.stars().balanceOf(player.getUuid());
        return MenuStack.of(Material.NETHER_STAR,
                MiniText.mm(Strings.text("menu.visitor-settings-menu.stars.title")),
                new Lore()
                        .add(Strings.text("menu.visitor-settings-menu.stars.currency"))
                        .add(Strings.text(own
                                ? "menu.visitor-settings-menu.stars.own"
                                : "menu.visitor-settings-menu.stars.visitor"))
                        .addEmpty()
                        .add(Strings.text("menu.visitor-settings-menu.stars.balance", "balance", balance))
                        .addEmpty()
                        .add(Strings.text("menu.visitor-settings-menu.stars.click")));
    }

    private void openStars(Player player) {
        StarsMenu.openFor(player);
    }

    // Offered only to a house manager or a player already previewing, so they always have a way out.
    private boolean showsVisitorMode(Player player) {
        return VisitorMode.isActive(player) || SandboxServices.isHouseManager(player);
    }

    private ItemStack visitorModeTile(Player player) {
        boolean on = VisitorMode.isActive(player);
        Lore lore = new Lore();
        for (String line : Strings.lines("menu.visitor-settings-menu.preview.description")) {
            lore.add(line);
        }
        lore.addEmpty()
                .add(Strings.text(on ? "menu.visitor-settings-menu.currently-on" : "menu.visitor-settings-menu.currently-off"))
                .addEmpty()
                .add(Strings.text("menu.visitor-settings-menu.click-toggle"));
        return MenuStack.of(Material.LEATHER_BOOTS,
                MiniText.mm(Strings.text("menu.visitor-settings-menu.preview.title")),
                lore);
    }

    private void toggleVisitorMode(Player player) {
        boolean now = VisitorTest.toggle(player);
        player.sendActionBar(now
                ? Msg.plain(Msg.WARN, Strings.text("menu.visitor-settings-menu.toggle.off"))
                : Msg.plain(Msg.SUCCESS, Strings.text("menu.visitor-settings-menu.toggle.on")));
        open(player);
    }

    @Override
    protected MenuGate gate() {
        return MenuGate.open("personal per-player settings, a guest's own view options");
    }
}
