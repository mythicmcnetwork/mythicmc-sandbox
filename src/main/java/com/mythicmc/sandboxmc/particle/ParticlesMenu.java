package com.mythicmc.sandboxmc.particle;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.builtin.StaticButton;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.menu.CloseButton;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.menu.HouseManageMenu;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

/**
 * The Particles hub: the ambient-particle placement tool and the Particle Studio. Trails are not equipped here; only
 * the set_trail action grants them.
 */
public final class ParticlesMenu extends ChestMenu {
    public static final String ICON = "✦";

    private static final int SLOT_INFO = 11;
    private static final int SLOT_STUDIO = 13;
    private static final int SLOT_AMBIENT = 15;

    public static void openFor(Player player) {
        if (SandboxServices.editableHouse(player, Capability.OPEN_MENU) == null) {
            Sounds.fail(player);
            return;
        }
        new ParticlesMenu().display(player);
    }

    private ParticlesMenu() {
        super(Strings.text("particle.particles-menu.title"), ChestSize.FIVE);
    }

    @Override
    protected void registerButtons() {
        Lore trailsLore = new Lore();
        trailsLore.wrap(Strings.text("particle.particles-menu.trails.description"));
        trailsLore.addEmpty();
        trailsLore.wrap(Strings.text("particle.particles-menu.trails.hint"));
        reg(SLOT_INFO, new StaticButton(MenuStack.of(Material.LEAD,
                MiniText.mm(Strings.text("particle.particles-menu.trails.name")), trailsLore)));

        Lore studioLore = new Lore();
        studioLore.wrap(Strings.text("particle.particles-menu.studio.description"));
        studioLore.addEmpty();
        studioLore.add(Strings.text("particle.particles-menu.studio.click"));
        reg(SLOT_STUDIO, new ClickTile(
                MenuStack.of(Material.NETHER_STAR, MiniText.mm(Strings.text("particle.particles-menu.studio.name", "icon", ICON)), studioLore),
                ParticlePresetsMenu::openFor));

        Lore ambientLore = new Lore();
        ambientLore.wrap(Strings.text("particle.particles-menu.ambient.description"));
        ambientLore.addEmpty();
        ambientLore.add(Strings.text("particle.particles-menu.ambient.click"));
        reg(SLOT_AMBIENT, new ClickTile(
                MenuStack.of(Material.BLAZE_ROD, MiniText.mm(Strings.text("particle.particles-menu.ambient.name")), ambientLore),
                ParticleStudioMenu::openForAmbient));

        reg(size.bottomCenter() - 1, ClickTile.back(Strings.text("particle.particles-menu.back-label"), p -> new HouseManageMenu().open(p)));
        reg(size.bottomCenter(), new CloseButton());
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm(Strings.text("particle.particles-menu.button.name", "icon", ICON));

        Lore lore = new Lore();
        lore.addEmpty();
        lore.wrap(Strings.text("particle.particles-menu.button.description"));
        lore.addEmpty();
        lore.add(Strings.text("particle.particles-menu.button.click"));

        return MenuStack.of(Material.NETHER_STAR, name, lore);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.DECOR);
    }
}
