package com.mythicmc.sandboxmc.build.masks.menu.editmask;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.masks.MaskItem;
import com.mythicmc.sandboxmc.build.masks.MaskWithData;
import com.mythicmc.sandboxmc.build.masks.menu.EditMaskItemMenu;
import com.mythicmc.sandboxmc.build.tools.menus.ToolDataType;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;

import java.util.List;


public class RemoveMaskFromItemButton implements ChestButton {
    private final EditMaskItemMenu menu;
    private final MaskWithData<?> mask;

    public RemoveMaskFromItemButton(EditMaskItemMenu menu, MaskWithData<?> mask) {
        this.menu = menu;
        this.mask = mask;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);
        MaskItem editedItem = menu.getMaskItem().withRemovedMask(mask.id());
        menu.updateMaskAndDisplay(player, editedItem);

        ToolDataType.MASK_BOUND.sendPit(player, MiniText.mm(Strings.text("build.masks.menu.editmask.remove-mask-from-item-button.removed", "mask", mask.type().getNameMM())));
        player.playSound(SoundEvent.ENTITY_ILLUSIONER_PREPARE_BLINDNESS, Pitch.rng(0.6, 0.2), 0.8);
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm(Strings.text("build.masks.menu.editmask.remove-mask-from-item-button.name"));

        List<MaskWithData<?>> masks = menu.getMaskItem().getMasks();

        Lore lore = new Lore();
        lore.wrap(Strings.text("build.masks.menu.editmask.remove-mask-from-item-button.lore", "hex", MaskItem.TEXT_HEX, "count", masks.size()));
        lore.addEmpty();
        lore.add(Strings.text("build.masks.menu.editmask.remove-mask-from-item-button.cta"));

        return MenuStack.of(Material.TNT, name, lore);
    }
}
