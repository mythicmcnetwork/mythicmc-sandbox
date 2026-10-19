package com.mythicmc.sandboxmc.build.menu.masks;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.masks.MaskCommand;
import com.mythicmc.sandboxmc.build.masks.MaskItem;
import com.mythicmc.sandboxmc.build.masks.MaskType;
import com.mythicmc.sandboxmc.build.masks.menu.EditMaskItemMenu;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;


public class MaskPickupButton implements ChestButton {
    private final MaskType<?> mask;

    public MaskPickupButton(MaskType<?> mask) {
        this.mask = mask;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);
        ItemStack given = mask.giveToPlayer(player);
        int slot = player.getInventoryExtras().getSlot(given);
        if (given == null || slot < 0) {
            return;
        }

        MaskItem maskItem = MaskItem.get(given);
        if (maskItem == null) {
            return;
        }

        ItemRef itemRef = ItemRef.slot(player, slot);
        new EditMaskItemMenu(player, maskItem, itemRef).display(player.getPlayer());
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm("<title>" + String.valueOf(mask.getName()));

        Lore lore = new Lore();
        lore.add(MiniText.mm("<cmd>" + String.valueOf(MaskCommand.ONE_LETTER) + " " + String.valueOf(mask.getCommandLabel())));
        lore.addEmpty();

        lore.add(mask.getDatalessDescription());
        lore.addEmpty();

        lore.add(Strings.text("build.menu.masks.mask-pickup-button.lore.cta"));

        return mask.getIcon().name(name).lore(lore).build();
    }
}
