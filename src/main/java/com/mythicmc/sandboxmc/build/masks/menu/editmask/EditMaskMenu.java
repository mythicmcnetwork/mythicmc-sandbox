package com.mythicmc.sandboxmc.build.masks.menu.editmask;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.builtin.GoBackButton;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.build.masks.MaskType;
import com.mythicmc.sandboxmc.build.masks.MaskWithData;
import com.mythicmc.sandboxmc.build.masks.menu.EditMaskItemMenu;
import com.mythicmc.sandboxmc.build.masks.menu.add.AddMaskToItemMenu;
import com.mythicmc.sandboxmc.build.masks.menu.material.MaskItemColorButton;
import com.mythicmc.sandboxmc.build.masks.menu.material.MaskItemTypeMenu;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;

public abstract class EditMaskMenu<Data> extends ChestMenu {
    protected final EditMaskItemMenu parent;
    protected final MaskWithData<Data> mask;

    public EditMaskMenu(EditMaskItemMenu parent, MaskWithData<Data> mask) {
        super((String.valueOf(mask.type().getName()) + Strings.text("build.masks.menu.editmask.edit-mask-menu.title-suffix")), ChestSize.SIX);
        this.parent = parent;
        this.mask = mask;
    }

    public EditMaskItemMenu getParent() {
        return parent;
    }

    public MaskWithData<Data> getMask() {
        return mask;
    }

    public Data getData() {
        return mask.data();
    }

    public void updateMaskAndDisplay(BuildPlayer player, MaskWithData<Data> mask) {
        parent.updateMaskAndDisplay(player, mask);
    }

    @Override
    protected void registerButtons() {
        if (parent.getMaskItem().getMasks().size() > 1) {
            reg(size.bottomCenter(), new GoBackButton(parent).withReloadOnClick(true));
            reg(size.bottomCenter() + 1, new RemoveMaskFromItemButton(parent, mask));
        } else {
            reg(40, new AddMaskToItemMenu(parent, mask.type()));

            reg(size.last(), new MaskItemTypeMenu(parent));
            reg(size.last() - 1, new MaskItemColorButton(parent));
        }
    }

    @Override
    public ItemStack renderButton(Player player) {
        MaskType<Data> maskType = mask.type();

        Component name = MiniText.mm(String.valueOf(maskType.getNameMM()) + Strings.text("build.masks.menu.editmask.edit-mask-menu.title-suffix"));

        Lore lore = new Lore();
        lore.add(maskType.getLore(mask.data(), mask.negated()));
        lore.addEmpty();
        lore.add(Strings.text("build.masks.menu.editmask.edit-mask-menu.cta"));

        return maskType.getIcon().name(name).lore(lore).build();
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
