package com.mythicmc.sandboxmc.build.masks.menu.material;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.support.ArmorFamily;
import com.mythicmc.sandboxmc.build.support.Repeat;
import com.mythicmc.sandboxmc.build.support.BlockFmt;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.masks.MaskItem;
import com.mythicmc.sandboxmc.build.masks.menu.EditMaskItemMenu;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;


public class MaskItemTypeButton implements ChestButton {
    private final EditMaskItemMenu menu;
    private final Material material;

    public MaskItemTypeButton(EditMaskItemMenu menu, Material material) {
        this.menu = menu;
        this.material = material;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        boolean selected = material == menu.getMaskItem().getMaterial();
        if (selected) {
            return;
        }

        BuildPlayer player = BuildPlayer.of(p);
        MaskItem edited = menu.getMaskItem().withMaterial(material);
        menu.updateMaskAndDisplay(player, edited);

        ArmorFamily armorFamily = ArmorFamily.get(material);
        Repeat.n(p.scheduler(), 3, 7, t -> player.playSound(armorFamily.equipSound(), 0.5 + 0.4 * t));
        player.sendPit(NamedTextColor.GREEN, Strings.text("build.masks.menu.material.mask-item-type-button.changed-title"), MiniText.mm(Strings.text("build.masks.menu.material.mask-item-type-button.changed", "material", BlockFmt.getName(material))));
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm(Strings.text("build.masks.menu.material.mask-item-type-button.title", "material", BlockFmt.getName(material)));

        boolean selected = material == menu.getMaskItem().getMaterial();

        Lore lore = new Lore();
        lore.add(MiniText.mm(Strings.text("build.masks.menu.material.mask-item-type-button.lore.header")));
        lore.addEmpty();
        if (selected) {
            lore.add(Strings.text("build.masks.menu.material.mask-item-type-button.lore.selected"));
        } else {
            lore.add(Strings.text("build.masks.menu.material.mask-item-type-button.lore.cta"));
        }

        com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2 builder = MenuStack.of(material).name(name).lore(lore);
        if (selected) {
            builder.glowing();
        }
        return builder.build();
    }
}
