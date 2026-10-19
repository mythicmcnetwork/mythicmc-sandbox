package com.mythicmc.sandboxmc.build.masks.menu.editmask;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.builtin.StaticButton;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.build.masks.MaskWithData;
import com.mythicmc.sandboxmc.build.masks.menu.EditMaskItemMenu;
import com.mythicmc.sandboxmc.build.masks.menu.editmask.toggle.NegateMaskToggleButton;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;


public class NoSettingsMaskMenu extends EditMaskMenu {
    public NoSettingsMaskMenu(EditMaskItemMenu parent, MaskWithData mask) {
        super(parent, mask);
    }

    @Override
    protected void registerButtons() {
        super.registerButtons();

        StaticButton noSettingsButton = mask.type().getIcon()
                .name(MiniText.mm(Strings.text("build.masks.menu.editmask.no-settings-mask-menu.title")))
                .lore(new Lore().wrap(Strings.text("build.masks.menu.editmask.no-settings-mask-menu.lore", "mask", mask.type().getNameMM())))
                .buildButton();
        reg(12, noSettingsButton);

        reg(14, new NegateMaskToggleButton(parent, mask));
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
