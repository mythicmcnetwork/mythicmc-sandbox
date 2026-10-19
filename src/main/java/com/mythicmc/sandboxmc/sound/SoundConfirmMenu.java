package com.mythicmc.sandboxmc.sound;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.Cta;
import com.mythicmc.sandboxmc.core.gui.builtin.StaticButton;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.function.Consumer;

/** Yes/no dialog in the Kloon style; both handlers own their navigation, so the menu just relays the click. */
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
        reg(11, choice("sound.confirm.confirm", "sound.confirm.confirm-cta", "<#7BE05D>", Material.LIME_WOOL, onConfirm));

        reg(13, new StaticButton(question));

        reg(15, choice("sound.confirm.cancel", "sound.confirm.cancel-cta", "<red>", Material.RED_WOOL, onCancel));
    }

    private ChestButton choice(String labelKey, String actionKey, String color, Material material, Consumer<Player> action) {
        return new ChestButton() {
            @Override public ItemStack renderButton(Player player) {
                Lore lore = new Lore().add(Cta.click(player, Strings.text(player, actionKey)));
                return MenuStack.of(material, MiniText.mm(color + Strings.text(player, labelKey)), lore);
            }
            @Override public void clickButton(Player player, ButtonClick click) { action.accept(player); }
        };
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
