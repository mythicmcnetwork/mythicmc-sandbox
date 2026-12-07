package com.mythicmc.sandboxmc.particle;

import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.function.Consumer;

/** The subject in the middle, Confirm left, Cancel right. */
final class ParticleConfirm extends ChestMenu {
    private final ItemStack question;
    private final Consumer<Player> onConfirm;
    private final Consumer<Player> onCancel;

    ParticleConfirm(String title, ItemStack question, Consumer<Player> onConfirm, Consumer<Player> onCancel) {
        super(title, ChestSize.THREE);
        this.question = question;
        this.onConfirm = onConfirm;
        this.onCancel = onCancel;
    }

    @Override
    protected void registerButtons() {
        reg(11, ClickTile.of(Material.LIME_DYE, "particle.particle-confirm.yes", onConfirm));
        reg(13, new ClickTile(question, onCancel));
        reg(15, ClickTile.of(Material.RED_DYE, "particle.particle-confirm.no", onCancel));
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
