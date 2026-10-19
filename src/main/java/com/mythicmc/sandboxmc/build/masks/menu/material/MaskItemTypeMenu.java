package com.mythicmc.sandboxmc.build.masks.menu.material;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.masks.menu.EditMaskItemMenu;
import com.mythicmc.sandboxmc.build.support.ArmorFamily;
import com.mythicmc.sandboxmc.build.support.ArmorSlot;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;


public class MaskItemTypeMenu extends ChestMenu {
    private final EditMaskItemMenu parent;

    public MaskItemTypeMenu(EditMaskItemMenu parent) {
        super(Strings.text("build.masks.menu.material.mask-item-type-menu.title"), ChestSize.SIX);
        this.parent = parent;
    }

    @Override
    protected void registerButtons() {
        ArmorFamily[] families = ArmorFamily.values();
        ArmorSlot[] slots = ArmorSlot.values();
        for (int i = 0; i < families.length; ++i) {
            ArmorFamily armorFamily = families[i];
            int topSlot = 11 + i;
            for (int j = 0; j < slots.length; ++j) {
                ArmorSlot armorSlot = slots[j];
                int slot = topSlot + j * 9;
                Material material = armorFamily.get(armorSlot);
                reg(slot, new MaskItemTypeButton(parent, material));
            }
        }

        reg().goBack(parent);
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm(Strings.text("build.masks.menu.material.mask-item-type-menu.button.title"));

        Lore lore = new Lore();
        lore.add(Strings.text("build.masks.menu.material.mask-item-type-menu.lore.header"));
        lore.addEmpty();
        lore.wrap(Strings.text("build.masks.menu.material.mask-item-type-menu.lore.description"));
        lore.addEmpty();
        lore.add(Strings.text("build.masks.menu.material.mask-item-type-menu.lore.cta"));

        return MenuStack.of(Material.ARMOR_STAND, name, lore);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
