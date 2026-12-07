package com.mythicmc.sandboxmc.sound;

import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.Cta;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.builtin.StaticButton;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.function.Consumer;

/** Yes/no dialog; both handlers own their navigation, so the menu just relays the click. */
final class SoundConfirmMenu extends ChestMenu {

    private final ItemStack question;
    private final Consumer<Player> onConfirm;
    private final Consumer<Player> onCancel;

    SoundConfirmMenu(String title, ItemStack question, Consumer<Player> onConfirm, Consumer<Player> onCancel) {
        super(title, ChestSize.THREE);
        this.question = question;
        this.onConfirm = onConfirm;
        this.onCancel = onCancel;
    }

    @Override
    protected void registerButtons() {
        reg(11, SoundUi.button(p -> SoundUi.item(Material.LIME_WOOL, "<#7BE05D>", Strings.text(p, "sound.confirm.confirm"),
                new Lore().add(Cta.click(p, Strings.text(p, "sound.confirm.confirm-cta")))), onConfirm));
        reg(13, new StaticButton(question));
        reg(15, SoundUi.button(p -> SoundUi.item(Material.RED_WOOL, "<red>", Strings.text(p, "sound.confirm.cancel"),
                new Lore().add(Cta.click(p, Strings.text(p, "sound.confirm.cancel-cta")))), onCancel));
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
