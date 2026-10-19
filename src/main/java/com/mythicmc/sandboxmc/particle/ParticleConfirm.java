package com.mythicmc.sandboxmc.particle;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.function.Consumer;

/** Kloon confirm menu: the subject in the middle, Confirm left, Cancel right. */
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
        Lore yes = new Lore();
        yes.wrap(Strings.text("particle.particle-confirm.yes.lore"));
        yes.addEmpty();
        yes.add(Strings.text("particle.particle-confirm.yes.cta"));
        reg(11, new ClickTile(
                MenuStack.of(Material.LIME_DYE, MiniText.mm(Strings.text("particle.particle-confirm.yes.name")), yes),
                onConfirm));

        reg(13, new ClickTile(question, onCancel));

        Lore no = new Lore();
        no.wrap(Strings.text("particle.particle-confirm.no.lore"));
        no.addEmpty();
        no.add(Strings.text("particle.particle-confirm.no.cta"));
        reg(15, new ClickTile(
                MenuStack.of(Material.RED_DYE, MiniText.mm(Strings.text("particle.particle-confirm.no.name")), no),
                onCancel));
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
