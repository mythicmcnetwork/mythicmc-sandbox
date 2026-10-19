package com.mythicmc.sandboxmc.build.masks.menu.add;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.masks.MaskItem;
import com.mythicmc.sandboxmc.build.masks.MaskType;
import com.mythicmc.sandboxmc.build.masks.MaskWithData;
import com.mythicmc.sandboxmc.build.masks.menu.EditMaskItemMenu;
import com.mythicmc.sandboxmc.build.tools.menus.ToolDataType;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.sound.SoundEvent;


public class AddMaskToItemButton implements ChestButton {
    private final EditMaskItemMenu menu;
    private final MaskType<?> mask;

    public AddMaskToItemButton(EditMaskItemMenu menu, MaskType<?> mask) {
        this.menu = menu;
        this.mask = mask;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);

        MaskWithData<?> maskWithData = mask.createDefault();
        MaskItem editedMaskItem = menu.getMaskItem().withAddedMask(maskWithData);

        menu.updateMaskAndDisplay(player, editedMaskItem);

        ToolDataType.MASK_BOUND.sendMsg(player, MiniText.mm(Strings.text("build.masks.menu.add.add-mask-to-item-button.added", "mask", mask.getNameMM())),
                SoundEvent.ENTITY_ILLUSIONER_PREPARE_BLINDNESS, 1.9, 0.8);
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm("<title>" + String.valueOf(mask.getName()));

        Lore lore = new Lore();

        lore.add(mask.getDatalessDescription());
        lore.addEmpty();

        lore.add(Strings.text("build.masks.menu.add.add-mask-to-item-button.cta"));

        return mask.getIcon().name(name).lore(lore).build();
    }
}
