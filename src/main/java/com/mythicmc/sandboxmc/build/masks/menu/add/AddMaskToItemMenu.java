package com.mythicmc.sandboxmc.build.masks.menu.add;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.masks.MaskType;
import com.mythicmc.sandboxmc.build.masks.MaskTypes;
import com.mythicmc.sandboxmc.build.masks.menu.EditMaskItemMenu;
import com.mythicmc.sandboxmc.build.menu.masks.MasksSelectionMenu;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.build.support.RandUtil;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import org.jetbrains.annotations.Nullable;


public class AddMaskToItemMenu extends ChestMenu {
    private final EditMaskItemMenu parent;
    private final MaskType<?> duplicateType;

    public AddMaskToItemMenu(EditMaskItemMenu parent, @Nullable MaskType<?> duplicateType) {
        super(Strings.text("build.masks.menu.add.add-mask-to-item-menu.title"));
        this.parent = parent;
        this.duplicateType = duplicateType;
    }

    @Override
    public void clickButton(Player player, ButtonClick click) {
        if (duplicateType != null && click.isRightClick()) {
            new AddMaskToItemButton(parent, duplicateType).clickButton(player, click);
            return;
        }

        super.clickButton(player, click);
    }

    @Override
    protected void registerButtons() {
        ChestLayouts.INSIDE.distribute(MaskTypes.getList(), (slot, mask) -> {
            reg(slot, new AddMaskToItemButton(parent, mask));
        });

        reg().goBack(parent);
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm(Strings.text("build.masks.menu.add.add-mask-to-item-menu.name"));

        Lore lore = new Lore();
        lore.wrap(Strings.text("build.masks.menu.add.add-mask-to-item-menu.description"));
        lore.addEmpty();
        if (duplicateType == null) {
            lore.add(Strings.text("build.masks.menu.add.add-mask-to-item-menu.cta.select"));
        } else {
            lore.add(Strings.text("build.masks.menu.add.add-mask-to-item-menu.cta.copy"));
            lore.add(Strings.text("build.masks.menu.add.add-mask-to-item-menu.cta.select-other"));
        }

        String icon = RandUtil.getRandom(MasksSelectionMenu.MASK_HEADS);
        return MenuStack.ofHead(icon).name(name).lore(lore).build();
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
