package com.mythicmc.sandboxmc.build.masks.impl.blocktype;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.build.masks.MaskWithData;
import com.mythicmc.sandboxmc.build.masks.menu.EditMaskItemMenu;
import com.mythicmc.sandboxmc.build.masks.menu.editmask.EditMaskMenu;
import com.mythicmc.sandboxmc.build.masks.menu.editmask.block.PickMaskBlockTypeButton;
import com.mythicmc.sandboxmc.build.masks.menu.editmask.toggle.NegateMaskToggleButton;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.minestom.server.event.inventory.InventoryPreClickEvent;

public class BlockTypeMaskMenu extends EditMaskMenu<BlockTypeMask.Data> {
    private final PickMaskBlockTypeButton pickBlockButton;

    public BlockTypeMaskMenu(EditMaskItemMenu parent, MaskWithData<BlockTypeMask.Data> mask) {
        super(parent, mask);

        this.pickBlockButton = new PickMaskBlockTypeButton(parent, this, false);
    }

    public BlockTypeMask.Data getData() {
        return mask.data();
    }

    @Override
    protected void registerButtons() {
        super.registerButtons();

        reg(12, pickBlockButton);
        reg(14, new NegateMaskToggleButton(parent, mask));
    }

    @Override
    public void handleClickPlayerInventoryWhileOpen(InventoryPreClickEvent event) {
        pickBlockButton.clickPlayerInventory(event);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
