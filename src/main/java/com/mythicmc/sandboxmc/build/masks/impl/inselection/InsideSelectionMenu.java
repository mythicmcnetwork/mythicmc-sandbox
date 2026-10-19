package com.mythicmc.sandboxmc.build.masks.impl.inselection;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.build.masks.MaskWithData;
import com.mythicmc.sandboxmc.build.masks.menu.EditMaskItemMenu;
import com.mythicmc.sandboxmc.build.masks.menu.editmask.EditMaskMenu;
import com.mythicmc.sandboxmc.build.masks.menu.editmask.toggle.MaskToggle;
import com.mythicmc.sandboxmc.build.masks.menu.editmask.toggle.MaskToggleButton;
import com.mythicmc.sandboxmc.build.masks.menu.editmask.toggle.NegateMaskToggleButton;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.minestom.server.item.Material;

import static com.mythicmc.sandboxmc.build.masks.impl.inselection.InsideSelectionMask.*;

public class InsideSelectionMenu extends EditMaskMenu<Data> {
    public static final MaskToggle<Data> INACTIVE_WHEN_NO_SELECTION = new MaskToggle<>(
            Material.WAXED_EXPOSED_COPPER_DOOR, Strings.text("build.masks.impl.inselection.inside-selection-menu.toggle.name"),
            MiniText.wrap(Strings.text("build.masks.impl.inselection.inside-selection-menu.toggle.description")),
            Data::isInactiveOnNoSelection, Data::setInactiveOnNoSelection);

    public InsideSelectionMenu(EditMaskItemMenu parent, MaskWithData<Data> mask) {
        super(parent, mask);
    }

    @Override
    protected void registerButtons() {
        super.registerButtons();

        reg(12, new MaskToggleButton<>(12, this, INACTIVE_WHEN_NO_SELECTION));
        reg(14, new NegateMaskToggleButton(this));
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
