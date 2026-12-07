package com.mythicmc.sandboxmc.particle;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.build.menu.CloseButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.builtin.StaticButton;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.menu.HouseManageMenu;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

/** The Particles hub: the ambient placement tool and the Particle Studio. Only set_trail grants trails. */
public final class ParticlesMenu extends ChestMenu {
    private static final String K = "particle.particles-menu.";

    public static void openFor(Player player) {
        if (SandboxServices.editableHouse(player, Capability.OPEN_MENU) == null) {
            Sounds.fail(player);
            return;
        }
        new ParticlesMenu().display(player);
    }

    private ParticlesMenu() {
        super(Strings.text(K + "title"), ChestSize.FIVE);
    }

    @Override
    protected void registerButtons() {
        reg(11, new StaticButton(MenuStack.of(Material.LEAD, MiniText.mm(Strings.text(K + "trails.name")),
                new Lore().wrap(Strings.text(K + "trails.description")).addEmpty().wrap(Strings.text(K + "trails.hint")))));
        reg(13, ClickTile.of(Material.NETHER_STAR, Strings.text(K + "studio.name", "icon", "✦"),
                Strings.text(K + "studio.description"), Strings.text(K + "studio.click"), ParticlePresetsMenu::openFor));
        reg(15, ClickTile.of(Material.BLAZE_ROD, Strings.text(K + "ambient.name"),
                Strings.text(K + "ambient.description"), Strings.text(K + "ambient.click"), ParticleStudioMenu::openForAmbient));
        reg(size.bottomCenter() - 1, ClickTile.back(Strings.text(K + "back-label"), p -> new HouseManageMenu().open(p)));
        reg(size.bottomCenter(), new CloseButton());
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.DECOR);
    }
}
